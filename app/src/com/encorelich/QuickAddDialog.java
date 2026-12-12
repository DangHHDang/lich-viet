package com.encorelich;

import android.app.Activity;
import android.app.Dialog;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * Quick add: one line to type in, read as it is typed ("Giỗ ông 12/3 âm", "họp 9h thứ 2"), then Lưu, or Chi tiết…
 * to finish it in the full editor. A line with no date goes on the day the calendar shows.
 */
final class QuickAddDialog {
    /** Called with the event to save when Lưu is pressed. */
    interface Saved {
        void save(Event e);
    }

    private QuickAddDialog() { }

    static void show(final Activity a, final int today, final int day, String initial, final Saved saved) {
        LinearLayout box = Ui.card(a);
        box.setPadding(Ui.dp(a, 18), Ui.dp(a, 16), Ui.dp(a, 18), Ui.dp(a, 14));
        box.addView(Ui.text(a, "Thêm sự kiện", 18, Ui.TEXT));
        int[] s = Lunar.date(day);
        Lunar.Date l = Days.lunar(day);
        TextView where = Ui.text(a, "Không ghi ngày thì vào " + QuickAdd.WEEKDAYS[Days.weekday(day)] + " " + s[0] + "/"
                + s[1] + " (" + l.day + "/" + l.month + " âm)", 12, Ui.MUTED);
        where.setPadding(0, Ui.dp(a, 2), 0, Ui.dp(a, 10));
        box.addView(where);

        final EditText field = Ui.field(a, "Giỗ ông 12/3 âm, họp 9h thứ 2…", initial);
        field.setSingleLine(true);
        field.setImeOptions(EditorInfo.IME_ACTION_DONE);
        box.addView(field);
        final TextView preview = Ui.text(a, "", 13, Ui.SOFT);
        preview.setPadding(Ui.dp(a, 2), Ui.dp(a, 10), Ui.dp(a, 2), 0);
        box.addView(preview);
        TextView tips = Ui.text(a, "Hiểu được: rằm, mùng 1, 12/3 âm, 25/12, mai, thứ 6, 9h, tối 8h, hằng năm…", 11,
                Ui.FAINT);
        tips.setPadding(Ui.dp(a, 2), Ui.dp(a, 8), Ui.dp(a, 2), Ui.dp(a, 12));
        box.addView(tips);

        final Dialog[] d = new Dialog[1];
        final QuickAdd.Result[] parsed = new QuickAdd.Result[1];
        LinearLayout buttons = new LinearLayout(a);
        buttons.addView(Ui.button(a, "Chi tiết…", false, v -> {
            d[0].dismiss();
            a.startActivity(parsed[0] != null ? EditActivity.forEvent(a, parsed[0].event) : EditActivity.forDay(a, day));
        }), Ui.weight(a, 3));
        final TextView save = Ui.button(a, "Lưu", true, v -> {
            if (parsed[0] == null) return;
            d[0].dismiss();
            saved.save(parsed[0].event);
        });
        buttons.addView(save, Ui.weight(a, 3));
        box.addView(buttons);

        TextWatcher watcher = new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence t, int start, int count, int after) { }

            @Override
            public void onTextChanged(CharSequence t, int start, int before, int count) { }

            @Override
            public void afterTextChanged(Editable t) {
                parsed[0] = QuickAdd.parse(t.toString(), today, day);
                preview.setText(parsed[0] == null ? "Gõ tên sự kiện, kèm ngày giờ nếu có." : parsed[0].summary);
                save.setAlpha(parsed[0] == null ? 0.45f : 1f);
            }
        };
        field.addTextChangedListener(watcher);
        watcher.afterTextChanged(field.getText());
        field.setOnEditorActionListener((v, actionId, e) -> {
            save.performClick();
            return true;
        });

        d[0] = Ui.dialog(a, box, ViewGroup.LayoutParams.WRAP_CONTENT);
        if (d[0].getWindow() != null) {
            d[0].getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE
                    | WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        }
        field.requestFocus();
        field.setSelection(field.length());
    }
}
