package com.ghora.zikrbar;

import android.app.Activity;
import android.content.res.ColorStateList;
import android.graphics.drawable.RippleDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import static com.ghora.zikrbar.Kit.*;

/** One virtue card opened as a full page. */
public class VirtueActivity extends Activity {

    static final String EXTRA_INDEX = "index";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        L.init(this);
        Kit k = new Kit(this);
        Theme.window(this);
        int idx = Math.max(0, Math.min(getIntent().getIntExtra(EXTRA_INDEX, 0), VirtueData.CARDS.length - 1));
        String[] card = VirtueData.CARDS[idx];

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL); // the text is Pashto
        root.setPadding(0, 0, 0, k.dp(32));

        LinearLayout h = new LinearLayout(this);
        h.setOrientation(LinearLayout.VERTICAL);
        h.setPadding(k.dp(18), k.dp(14), k.dp(18), k.dp(22));
        h.setBackground(k.headerBackground());
        TextView back = k.strong((L.rtl() ? "→  " : "←  ") + L.t("back"), 14, 0xE6FFFFFF);
        back.setPaddingRelative(k.dp(14), k.dp(6), k.dp(16), k.dp(8));
        back.setBackground(new RippleDrawable(ColorStateList.valueOf(0x40FFFFFF), k.rounded(0x26FFFFFF, 18, 0x40FFFFFF), null));
        back.setOnClickListener(v -> finish());
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        bp.gravity = Gravity.START;
        h.addView(back, bp);
        root.addView(h);

        LinearLayout c = k.card("✦", card[0], null);
        for (String para : card[2].split("\n\n|\n")) {
            if (para.trim().isEmpty()) continue;
            TextView t;
            if (para.startsWith("#")) {
                t = k.title(para.substring(1), 17, GREEN);
                t.setPadding(0, k.dp(16), 0, k.dp(2));
            } else if (para.startsWith("@")) {
                t = k.arabic(para.substring(1), 21, INK);
                t.setTextDirection(View.TEXT_DIRECTION_RTL);
                t.setLineSpacing(0, 1.5f);
                t.setPadding(0, k.dp(10), 0, k.dp(4));
            } else {
                t = k.text(para, 16, INK);
                t.setLineSpacing(0, 1.5f);
                t.setPadding(0, k.dp(6), 0, 0);
            }
            t.setTextDirection(View.TEXT_DIRECTION_RTL);
            t.setGravity(Gravity.START);
            c.addView(t, k.matchWrap());
        }
        root.addView(c);

        ScrollView scroll = new ScrollView(this);
        scroll.addView(root);
        setContentView(scroll);
    }
}
