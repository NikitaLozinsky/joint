package org.milk13.joint.server.board;

import java.util.List;
import org.milk13.joint.protocol.api.*;
import org.milk13.joint.server.auth.User;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class BoardController {
    private final BoardService boards;

    public BoardController(BoardService boards) {
        this.boards = boards;
    }

    @GetMapping("/boards")
    public List<BoardSummary> list(@AuthenticationPrincipal User user, @RequestParam(required = false) Long chatId) {
        return boards.list(user, chatId);
    }

    @GetMapping("/boards/{id}")
    public Board get(@AuthenticationPrincipal User user, @PathVariable long id) {
        return boards.get(user, id);
    }

    @GetMapping("/cards")
    public List<CardRef> assigned(@AuthenticationPrincipal User user, @RequestParam String assignee) {
        return boards.assigned(user, assignee);
    }

    @PostMapping("/boards")
    public BoardPatch createBoard(@AuthenticationPrincipal User user, @RequestBody CreateBoardRequest request) {
        return boards.createBoard(user, request);
    }

    @PatchMapping("/boards/{id}")
    public BoardPatch updateBoard(@AuthenticationPrincipal User user, @PathVariable long id,
            @RequestBody UpdateBoardRequest request) {
        return boards.updateBoard(user, id, request);
    }

    @DeleteMapping("/boards/{id}")
    public BoardPatch deleteBoard(@AuthenticationPrincipal User user, @PathVariable long id) {
        return boards.deleteBoard(user, id);
    }

    @PostMapping("/boards/{id}/columns")
    public BoardPatch createColumn(@AuthenticationPrincipal User user, @PathVariable long id,
            @RequestBody CreateColumnRequest request) {
        return boards.createColumn(user, id, request);
    }

    @PatchMapping("/columns/{id}")
    public BoardPatch updateColumn(@AuthenticationPrincipal User user, @PathVariable long id,
            @RequestBody UpdateColumnRequest request) {
        return boards.updateColumn(user, id, request);
    }

    @PostMapping("/columns/{id}/move")
    public BoardPatch moveColumn(@AuthenticationPrincipal User user, @PathVariable long id,
            @RequestBody MoveColumnRequest request) {
        return boards.moveColumn(user, id, request);
    }

    @DeleteMapping("/columns/{id}")
    public BoardPatch deleteColumn(@AuthenticationPrincipal User user, @PathVariable long id) {
        return boards.deleteColumn(user, id);
    }

    @PostMapping("/boards/{id}/cards")
    public BoardPatch createCard(@AuthenticationPrincipal User user, @PathVariable long id,
            @RequestBody CreateCardRequest request) {
        return boards.createCard(user, id, request);
    }

    @PatchMapping("/cards/{id}")
    public BoardPatch updateCard(@AuthenticationPrincipal User user, @PathVariable long id,
            @RequestBody UpdateCardRequest request) {
        return boards.updateCard(user, id, request);
    }

    @PostMapping("/cards/{id}/move")
    public BoardPatch moveCard(@AuthenticationPrincipal User user, @PathVariable long id,
            @RequestBody MoveCardRequest request) {
        return boards.moveCard(user, id, request);
    }

    @DeleteMapping("/cards/{id}")
    public BoardPatch deleteCard(@AuthenticationPrincipal User user, @PathVariable long id) {
        return boards.deleteCard(user, id);
    }
}
