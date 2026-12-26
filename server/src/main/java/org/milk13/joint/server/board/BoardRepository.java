package org.milk13.joint.server.board;

import static org.milk13.joint.protocol.ErrorCodes.NOT_FOUND;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.List;
import org.milk13.joint.protocol.api.*;
import org.milk13.joint.server.JointException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class BoardRepository {
    private static final String SUMMARY = """
            SELECT b.*, COUNT(c.id) AS total, SUM(CASE WHEN c.id IS NOT NULL THEN k.done ELSE 0 END) AS finished
            FROM boards b LEFT JOIN board_columns k ON k.board_id=b.id
            LEFT JOIN cards c ON c.column_id=k.id AND c.board_id=b.id
            """;
    private static final String CARDS = """
            SELECT c.*, a.username AS assignee, u.username AS creator,
                   k.title AS column_title, k.done, b.title AS board_title
            FROM cards c JOIN users u ON u.id=c.created_by LEFT JOIN users a ON a.id=c.assignee_id
            JOIN board_columns k ON k.id=c.column_id JOIN boards b ON b.id=c.board_id
            """;
    private final JdbcClient jdbc;

    BoardRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    private static BoardSummary summary(ResultSet rs, int row) throws SQLException {
        return new BoardSummary(rs.getLong("id"), rs.getLong("chat_id"), rs.getString("title"),
                rs.getString("template"), rs.getLong("version"), rs.getInt("total"), rs.getInt("finished"),
                Instant.ofEpochMilli(rs.getLong("updated_at")));
    }

    private static Card card(ResultSet rs, int row) throws SQLException {
        return new Card(rs.getLong("id"), rs.getLong("board_id"), rs.getLong("column_id"),
                rs.getLong("position"), rs.getString("title"), rs.getString("description"),
                rs.getString("assignee"), rs.getString("creator"), Instant.ofEpochMilli(rs.getLong("created_at")),
                Instant.ofEpochMilli(rs.getLong("updated_at")));
    }

    List<BoardSummary> list(long user, Long chat) {
        return jdbc.sql(SUMMARY + """
                JOIN chat_members m ON m.chat_id=b.chat_id
                WHERE m.user_id=? AND (? IS NULL OR b.chat_id=?)
                GROUP BY b.id ORDER BY b.updated_at DESC, b.id DESC
                """).params(user, chat, chat).query(BoardRepository::summary).list();
    }

    List<CardRef> assigned(long user) {
        return jdbc.sql(CARDS + """
                JOIN chat_members m ON m.chat_id=b.chat_id AND m.user_id=c.assignee_id
                WHERE c.assignee_id=? ORDER BY k.done, c.updated_at DESC, c.id
                """).param(user).query((rs, row) -> new CardRef(card(rs, row), rs.getString("board_title"),
                        rs.getString("column_title"), rs.getBoolean("done"))).list();
    }

    BoardSummary summary(long id) {
        return jdbc.sql(SUMMARY + "WHERE b.id=? GROUP BY b.id").param(id)
                .query(BoardRepository::summary).optional().orElseThrow(BoardRepository::missing);
    }

    private static JointException missing() {
        return new JointException(NOT_FOUND, "Board, column or card not found");
    }

    long boardOfColumn(long id) {
        return jdbc.sql("SELECT board_id FROM board_columns WHERE id=?").param(id)
                .query(Long.class).optional().orElseThrow(BoardRepository::missing);
    }

    long boardOfCard(long id) {
        return jdbc.sql("SELECT board_id FROM cards WHERE id=?").param(id)
                .query(Long.class).optional().orElseThrow(BoardRepository::missing);
    }

    long create(long chat, String title, String template, long user, long now) {
        return jdbc.sql("""
                INSERT INTO boards(chat_id,title,template,created_by,created_at,updated_at)
                VALUES (?,?,?,?,?,?) RETURNING id
                """).params(chat, title, template, user, now, now).query(Long.class).single();
    }

    void advance(long board, String title, long now) {
        jdbc.sql("UPDATE boards SET title=?, version=version+1, updated_at=? WHERE id=?")
                .params(title, now, board).update();
    }

    void deleteBoard(long board) {
        jdbc.sql("DELETE FROM boards WHERE id=?").param(board).update();
    }

    List<BoardColumn> columns(long board) {
        return jdbc.sql("SELECT * FROM board_columns WHERE board_id=? ORDER BY position").param(board)
                .query((rs, row) -> new BoardColumn(rs.getLong("id"), board, rs.getString("title"),
                        rs.getInt("position"), rs.getBoolean("done"))).list();
    }

    void addColumn(long board, String title, int index, boolean done) {
        jdbc.sql("INSERT INTO board_columns(board_id,title,position,done) VALUES (?,?,?,?)")
                .params(board, title, index, done).update();
    }

    void editColumn(long id, String title, Boolean done) {
        jdbc.sql("UPDATE board_columns SET title=COALESCE(?,title), done=COALESCE(?,done) WHERE id=?")
                .params(title, done, id).update();
    }

    void deleteColumn(long id) {
        jdbc.sql("DELETE FROM board_columns WHERE id=?").param(id).update();
    }

    void orderColumns(List<Long> ids) {
        for (int i = 0; i < ids.size(); i++) {
            jdbc.sql("UPDATE board_columns SET position=? WHERE id=?").params(i, ids.get(i)).update();
        }
    }

    List<Card> cards(long board) {
        return jdbc.sql(CARDS + "WHERE c.board_id=? ORDER BY c.position,c.id").param(board)
                .query(BoardRepository::card).list();
    }

    Card card(long id) {
        return jdbc.sql(CARDS + "WHERE c.id=?").param(id).query(BoardRepository::card).single();
    }

    long addCard(long board, long column, String title, String description, Long assignee, long user, long now) {
        return jdbc.sql("""
                INSERT INTO cards(board_id,column_id,position,title,description,assignee_id,created_by,created_at,updated_at)
                VALUES (?,?,(SELECT COALESCE(MAX(position),0)+1024 FROM cards WHERE column_id=?),?,?,?,?,?,?)
                RETURNING id
                """).params(board, column, column, title, description, assignee, user, now, now)
                .query(Long.class).single();
    }

    void editCard(long id, String title, String description, boolean assign, Long assignee, long now) {
        jdbc.sql("""
                UPDATE cards SET title=COALESCE(?,title), description=COALESCE(?,description),
                    assignee_id=CASE WHEN ? THEN ? ELSE assignee_id END, updated_at=? WHERE id=?
                """).params(title, description, assign, assignee, now, id).update();
    }

    void deleteCard(long id) {
        jdbc.sql("DELETE FROM cards WHERE id=?").param(id).update();
    }

    record Slot(long id, long position) {
    }

    List<Slot> slots(long column) {
        return jdbc.sql("SELECT id,position FROM cards WHERE column_id=? ORDER BY position,id")
                .param(column).query((rs, row) -> new Slot(rs.getLong(1), rs.getLong(2))).list();
    }

    void move(long id, long column, long position, long now) {
        jdbc.sql("UPDATE cards SET column_id=?, position=?, updated_at=? WHERE id=?")
                .params(column, position, now, id).update();
    }
}
