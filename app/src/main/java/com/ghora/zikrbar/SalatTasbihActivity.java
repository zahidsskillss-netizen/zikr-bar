package com.ghora.zikrbar;

import android.app.Activity;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** How to pray Salat al-Tasbih: the dhikr, the seven steps of one rak'a with pictures and counts, the virtue (collapsible). */
public class SalatTasbihActivity extends Activity {

    private Kit k;
    private LinearLayout root;

    private static String tr(String ps, String fa, String en) {
        switch (L.lang) {
            case L.EN: return en;
            case L.PS: return ps;
            default: return fa;
        }
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        L.init(this);
        k = new Kit(this);
        Theme.window(this);

        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setLayoutDirection(L.rtl() ? View.LAYOUT_DIRECTION_RTL : View.LAYOUT_DIRECTION_LTR);
        root.setPadding(0, 0, 0, k.dp(32));
        header();
        zikrCard();
        virtueCard();
        stepsCard();
        totalsCard();
        otherCard();
        endCard();
        sourceCard();

        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        sv.addView(root);
        setContentView(sv);
    }

    private int ink() { return Theme.dark && Theme.glass ? 0xFFEFFFFC : Kit.INK; }
    private int sub() { return Theme.dark && Theme.glass ? 0xFFC5D3CC : Kit.MUTED; }
    private int figColor() { return Theme.dark && Theme.glass ? 0xFFF3E3A5 : 0xFF0A0F0C; }

    private LinearLayout card() {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(k.dp(16), k.dp(14), k.dp(16), k.dp(14));
        c.setBackground(k.glass(22));
        LinearLayout.LayoutParams lp = k.matchWrap();
        lp.setMargins(k.dp(14), k.dp(12), k.dp(14), 0);
        root.addView(c, lp);
        return c;
    }

    private TextView pill(String text) {
        TextView t = k.strong(text, 13, 0xFFFFF0B0);
        t.setPadding(k.dp(14), k.dp(3), k.dp(14), k.dp(5));
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{Kit.GREEN2, Kit.DARK});
        g.setCornerRadius(k.dp(15));
        g.setStroke(k.dp(1.4f), Kit.GOLD_LINE);
        t.setBackground(g);
        return t;
    }

    private TextView head(String s) {
        TextView t = k.title("✦  " + s, 16, Theme.dark && Theme.glass ? 0xFFFFF0B0 : Kit.GREEN);
        t.setPadding(0, 0, 0, k.dp(6));
        return t;
    }

    private TextView body(String s) {
        TextView t = k.text(s, 13.5f, sub());
        t.setLineSpacing(k.dp(4), 1f);
        return t;
    }

    private void header() {
        LinearLayout h = new LinearLayout(this);
        h.setOrientation(LinearLayout.VERTICAL);
        h.setGravity(Gravity.CENTER_HORIZONTAL);
        h.setPadding(k.dp(18), k.dp(14), k.dp(18), k.dp(14));
        if (Theme.glass) h.setBackgroundColor(0);
        else h.setBackground(k.headerBackground());
        TextView back = k.strong((L.rtl() ? "→  " : "←  ") + L.t("back"), 14, Theme.glass ? 0xFFFFFFFF : 0xE6FFFFFF);
        back.setPaddingRelative(k.dp(14), k.dp(6), k.dp(16), k.dp(8));
        back.setBackground(k.rounded(0x33FFFFFF, 18, 0x40FFFFFF));
        back.setOnClickListener(v -> finish());
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-2, -2);
        bp.gravity = Gravity.START;
        h.addView(back, bp);
        TextView t = k.title(tr("د تسبیح مونښ", "نماز تسبیح", "Salat al-Tasbih"), 26, 0xFFFFF0B0);
        t.setGravity(Gravity.CENTER);
        t.setPadding(k.dp(30), k.dp(8), k.dp(30), k.dp(12));
        GradientDrawable pg = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{Kit.GREEN2, Kit.DARK});
        pg.setCornerRadius(k.dp(26));
        pg.setStroke(k.dp(2.4f), Kit.GOLD_LINE);
        t.setBackground(pg);
        LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(-2, -2);
        tl.topMargin = k.dp(6);
        h.addView(t, tl);
        root.addView(h);
    }

    private void zikrCard() {
        LinearLayout c = card();
        c.addView(head(tr("ذکر چې په دې مونښ کې وایي", "ذکری که در این نماز گفته می‌شود", "The dhikr said in this prayer")));
        TextView z = k.arabic("سُبْحَانَ اللَّهِ، وَالْحَمْدُ لِلَّهِ،\nوَلَا إِلَٰهَ إِلَّا اللَّهُ، وَاللَّهُ أَكْبَرُ", 24, Theme.dark && Theme.glass ? 0xFFFFF0B0 : Kit.DARK);
        z.setGravity(Gravity.CENTER);
        z.setLineSpacing(k.dp(6), 1f);
        c.addView(z);
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER);
        row.setPadding(0, k.dp(10), 0, 0);
        String[] bs = {tr("۷۵ خله په هر رکعت", "۷۵ بار در هر رکعت", "75 per rak'a"),
                tr("۳۰۰ ټول", "۳۰۰ مجموع", "300 total"),
                tr("۴ رکعته", "۴ رکعت", "4 rak'as")};
        for (String s : bs) {
            TextView p = pill(s);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
            lp.setMargins(k.dp(4), 0, k.dp(4), 0);
            row.addView(p, lp);
        }
        c.addView(row);
    }

    private void virtueCard() {
        LinearLayout c = card();
        c.addView(head(tr("فضیلت", "فضیلت", "Virtue")));
        final String full = tr(
                "• د دې مونښ په کولو د انسان مخکنی، وروستنی، نوي، زاړه، کوچني، لوی، ښکاره او پټ ټول گناهونه بخښل کیږي.\n• نبی کریم ﷺ دا مونښ خپل کاکا عباس رضي الله عنه ته ونیولی، او ویې ویل: چې که وکولای شی هره ورښ یې وکړه، که نه هره اوونی، که نه هر کال، که نه په ژوند کې یو وار.\n• د غم، تکلیف او سختی پر وخت ډیر ګټور دی. ابو عثمان راهدي رحمه الله وایي چې ما د دې په ړنګ بل عمل نه دی لیدلی.\n• د شپې د تهجد پر مهال یا د ورکې هر وخت، له مکروهو وختونو پرته.",
                "• با انجام این نماز همه گناهان — پیشین و پسین، کهنه و نو، کوچک و بزرگ، آشکارا و پنهان — آمرزیده می‌شود.\n• پیامبر اکرم ﷺ این نماز را به عمویش عباس رضی الله عنه آموخت و فرمود: اگر توانستی هر روز، وگرنه هر هفته، وگرنه هر سال، وگرنه یک‌بار در عمر.\n• در غم و سختی بسیار سودمند است. ابوعثمان راهدی رحمه الله گفته عملی مانند آن ندیده‌ام.\n• در شب هنگام تهجد یا هر وقت روز، غیر از اوقات مکروه.",
                "• All sins are forgiven for the one who prays it: earlier and later, old and new, small and great, hidden and open.\n• The Prophet ﷺ taught it to his uncle Abbas (may Allah be pleased with him): pray it daily if you can; if not, weekly; if not, yearly; if not, once in a lifetime.\n• It is very beneficial in times of grief and hardship. Abu Uthman al-Zahid (may Allah have mercy on him) said he saw no deed as beneficial.\n• Best at night (tahajjud) or any time of day except disliked times.");
        final TextView t = body(full);
        t.setMaxLines(3);
        t.setEllipsize(TextUtils.TruncateAt.END);
        c.addView(t);
        final TextView more = pill(tr("نور وګوره ▾", "بیشتر ▾", "Read more ▾"));
        LinearLayout.LayoutParams ml = new LinearLayout.LayoutParams(-2, -2);
        ml.topMargin = k.dp(8);
        more.setOnClickListener(v -> {
            boolean open = t.getMaxLines() > 3;
            t.setMaxLines(open ? 3 : 100);
            t.setEllipsize(open ? TextUtils.TruncateAt.END : null);
            more.setText(open ? tr("نور وګوره ▾", "بیشتر ▾", "Read more ▾") : tr("لنځ کړه ▴", "کمتر ▴", "Show less ▴"));
        });
        c.addView(more, ml);
    }

    private void stepsCard() {
        LinearLayout c = card();
        c.addView(head(tr("یو رکعت ګام په ګام", "یک رکعت گام به گام", "One rak'a step by step")));
        int[] figs = {R.drawable.sal_qiyam, R.drawable.sal_qira, R.drawable.sal_ruku, R.drawable.sal_qawma, R.drawable.sal_sajda1, R.drawable.sal_jalsa, R.drawable.sal_sajda1};
        int[] cnt = {15, 10, 10, 10, 10, 10, 10};
        String[] ti = {
                tr("قیام: تکبیر، ثنا", "قیام: تکبیر، ثنا", "Standing: takbir, thana"),
                tr("فاتحه او سورت", "فاتحه و سوره", "Fatiha and a surah"),
                tr("رکوع", "رکوع", "Ruku"),
                tr("قومه (له رکوع پاښیدل)", "قومه (برخاستن از رکوع)", "Qawma (rising from ruku)"),
                tr("لومړۍ سجده", "سجده اول", "First sujood"),
                tr("د دوو سجدو ترمنښ ناسته", "نشستن بین دو سجده", "Sitting between the sujood"),
                tr("دویمه سجده", "سجده دوم", "Second sujood")};
        String[] sa = {
                tr("«الله أكبر» او «سبحانك اللهم…» وروسته:", "«الله أکبر» و «سبحانک اللهم…» سپس:", "\"Allahu akbar\" and \"Subhanaka Allahumma…\" then:"),
                tr("اعوذ، بسم الله، الحمد او یو سورت وروسته:", "اعوذ، بسم الله، الحمد و یک سوره سپس:", "A'udhu, Bismillah, Al-Fatiha and a surah, then:"),
                tr("«سبحان ربي العظيم» ۳ خله (یا طاق خله)، بیا:", "«سبحان ربی العظیم» ۳ بار، سپس:", "\"Subhana rabbiyal-azim\" 3 times, then:"),
                tr("«سمع الله لمن حمده، ربنا لك الحمد» بیا:", "«سمع الله لمن حمده، ربنا لك الحمد» سپس:", "\"Sami'a Allahu liman hamidah, Rabbana lakal-hamd\" then:"),
                tr("«سبحان ربي الأعلى» ۳ خله، بیا:", "«سبحان ربی الأعلى» ۳ بار، سپس:", "\"Subhana rabbiyal-a'la\" 3 times, then:"),
                tr("دلته هم:", "اینجا هم:", "Here too:"),
                tr("«سبحان ربي الأعلى» ۳ خله، بیا:", "«سبحان ربی الأعلى» ۳ بار، سپس:", "\"Subhana rabbiyal-a'la\" 3 times, then:")};
        for (int i = 0; i < 7; i++) {
            if (i > 0) {
                View sep = new View(this);
                sep.setBackgroundColor((Kit.GOLD_LINE & 0xFFFFFF) | 0x66000000);
                LinearLayout.LayoutParams sl = new LinearLayout.LayoutParams(-1, Math.max(1, k.dp(1)));
                sl.setMargins(0, k.dp(6), 0, k.dp(6));
                c.addView(sep, sl);
            }
            c.addView(step(i + 1, figs[i], ti[i], sa[i], cnt[i]));
        }
    }

    private View step(int n, int fig, String title, String says, int count) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        FrameLayout box = new FrameLayout(this);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Theme.dark && Theme.glass ? 0x1FFFFFFF : 0xFFFFFDF1);
        bg.setCornerRadius(k.dp(20));
        bg.setStroke(k.dp(1.8f), Kit.GOLD_LINE);
        box.setBackground(bg);
        ImageView iv = new ImageView(this);
        iv.setImageResource(fig);
        iv.setColorFilter(figColor());
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        iv.setPadding(k.dp(8), k.dp(8), k.dp(8), k.dp(8));
        box.addView(iv, new FrameLayout.LayoutParams(-1, -1));
        TextView nb = k.strong(L.num(n), 12, 0xFFFFF0B0);
        nb.setGravity(Gravity.CENTER);
        GradientDrawable ng = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{Kit.GREEN2, Kit.DARK});
        ng.setShape(GradientDrawable.OVAL);
        ng.setStroke(k.dp(1.4f), Kit.GOLD_LINE);
        nb.setBackground(ng);
        FrameLayout.LayoutParams nlp = new FrameLayout.LayoutParams(k.dp(24), k.dp(24), Gravity.TOP | Gravity.END);
        nlp.setMargins(k.dp(2), k.dp(2), k.dp(2), 0);
        box.addView(nb, nlp);
        row.addView(box, new LinearLayout.LayoutParams(k.dp(88), k.dp(100)));

        LinearLayout tx = new LinearLayout(this);
        tx.setOrientation(LinearLayout.VERTICAL);
        tx.setPaddingRelative(k.dp(12), 0, 0, 0);
        TextView t = k.title(title, 15, ink());
        tx.addView(t);
        TextView s = k.text(says, 12.5f, sub());
        s.setLineSpacing(k.dp(2), 1f);
        tx.addView(s);
        TextView p = pill(tr(L.num(count) + " خله ذکر", L.num(count) + " بار ذکر", L.num(count) + " times dhikr"));
        LinearLayout.LayoutParams pl = new LinearLayout.LayoutParams(-2, -2);
        pl.topMargin = k.dp(6);
        tx.addView(p, pl);
        row.addView(tx, new LinearLayout.LayoutParams(0, -2, 1f));
        return row;
    }

    private void totalsCard() {
        LinearLayout c = card();
        c.setBackground(k.greenGradient(22));
        LinearLayout row = new LinearLayout(this);
        row.setWeightSum(3);
        String[][] d = {
                {"75", tr("په یو رکعت", "در یک رکعت", "per rak'a")},
                {"4", tr("رکعته", "رکعت", "rak'as")},
                {"300", tr("ټول خله", "مجموع", "total")}};
        for (String[] x : d) {
            LinearLayout col = new LinearLayout(this);
            col.setOrientation(LinearLayout.VERTICAL);
            col.setGravity(Gravity.CENTER);
            col.addView(k.title(L.num(Integer.parseInt(x[0])), 24, 0xFFFFE27A));
            col.addView(k.strong(x[1], 12.5f, 0xFFFFF0B0));
            row.addView(col, new LinearLayout.LayoutParams(0, -2, 1f));
        }
        c.addView(row);
    }

    private void otherCard() {
        LinearLayout c = card();
        c.addView(head(tr("نور رکعتونه", "سایر رکعتها", "The other rak'as")));
        c.addView(body(tr(
                "۲، ۳ او ۴ رکعت په همدې ترتیب دي. توپیز دا دی چې د رکعت په پیل کې، له بسم الله او فاتحې مخکې، لومړۍ ۱۵ خله ذکر وایې (له ثنا پرته).",
                "رکعت ۲، ۳ و ۴ همین ترتیب است. تفاوت: در آغاز رکعت، پیش از بسم الله و فاتحه، ابتدا ۱۵ بار ذکر گفته می‌شود (بدون ثنا).",
                "Rak'as 2, 3 and 4 follow the same order. The difference: at the start of the rak'a, before Bismillah and Fatiha, say the dhikr 15 times first (no thana).")));
    }

    private void endCard() {
        LinearLayout c = card();
        c.addView(head(tr("ناستې او سلام", "نشستن و سلام", "Sitting and salam")));
        c.addView(body(tr(
                "نیت د همې کونې شون زمینه یو دی. د دویم رکعت په ناسته کې تشهد تر «عبده ورسوله» ویل کیږي او بیا پاښیږی. د ښوم رکعت په پای کې بښپر تشهد، درود، «ربنا آتنا في الدنيا حسنة…» او سلام.",
                "نیت همه چهار رکعت یکی است. در نشستن رکعت دوم تشهد تا «عبده ورسوله» گفته می‌شود و برمی‌خیزی. در پایان رکعت چهارم تشهد کامل، درود، «ربنا آتنا…» و سلام.",
                "One niyyah for all four rak'as. In the sitting after rak'a 2 say tashahhud up to \"abduhu wa rasuluh\", then stand. At the end of rak'a 4: full tashahhud, durood, \"Rabbana atina…\" and salam.")));
    }

    private void sourceCard() {
        LinearLayout c = card();
        c.addView(head(tr("سرچینې", "منبع", "Source")));
        c.addView(body(tr(
                "د ترمذي روایت له عبدالله بن مبارک خخه، او د مدرسو متنونو سره پرتله شوی. د حدیث د سند په اړه علماو توپیز لري، د عمل پرې مخکې خپل عالم ته مراجعه وکړئ.",
                "روایت ترمذی از عبدالله بن مبارک، با متون مدارس مقایسه شده. علما در سند حدیث اختلاف دارند؛ قبل از عمل از عالم خود بپرسید.",
                "Narration of al-Tirmidhi from Abdullah ibn al-Mubarak, compared with madrasa texts. Scholars differ on the hadith's chain; ask your own scholar before acting on it.")));
    }
}
