package org.milk13.joint.client.tui.screen;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class LineEditorTest {

    @Test
    void editsByWholeCharactersAlsoEmoji() {
        LineEditor editor = new LineEditor(true);
        editor.insert("hi 👋🏽");
        editor.backspace(); // the emoji with its skin tone is one character
        assertThat(editor.text()).isEqualTo("hi ");
        editor.insert("ok");
        editor.left();
        editor.left();
        editor.insert("[");
        assertThat(editor.text()).isEqualTo("hi [ok");
        editor.home();
        editor.delete();
        assertThat(editor.text()).isEqualTo("i [ok");
        editor.end();
        editor.deleteWordBefore();
        assertThat(editor.text()).isEqualTo("i ");
    }

    @Test
    void controlCharactersAreNotTypedAndLineBreaksOnlyWhereAllowed() {
        LineEditor message = new LineEditor(true);
        message.insert("a\u001bb\tc\nd");
        assertThat(message.text()).isEqualTo("ab c\nd");
        LineEditor name = new LineEditor(false);
        name.insert("x\ny");
        name.newLine();
        assertThat(name.text()).isEqualTo("xy");
    }

    @Test
    void layoutWrapsAtTheFieldWidthAndKeepsTheCursorVisible() {
        LineEditor editor = new LineEditor(true);
        editor.insert("abcdefgh");
        LineEditor.Layout layout = editor.layout(5, false);
        assertThat(layout.rows()).containsExactly("abcde", "fgh");
        assertThat(layout.cursorRow()).isEqualTo(1);
        assertThat(layout.cursorColumn()).isEqualTo(3);

        editor.set("abcde");
        layout = editor.layout(5, false);
        // The cursor after a full row stands at the start of the next one.
        assertThat(layout.rows()).containsExactly("abcde", "");
        assertThat(layout.cursorRow()).isEqualTo(1);
        assertThat(layout.cursorColumn()).isZero();

        editor.set("one\ntwo");
        editor.home();
        layout = editor.layout(10, false);
        assertThat(layout.rows()).containsExactly("one", "two");
        assertThat(layout.cursorRow()).isEqualTo(1);
        assertThat(layout.cursorColumn()).isZero();

        editor.set("secret");
        assertThat(editor.layout(10, true).rows()).containsExactly("••••••");
    }
}
