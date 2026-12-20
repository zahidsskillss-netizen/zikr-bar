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

    private long adT0 = System.currentTimeMillis();
    private boolean adAsked;

    @Override
    public void finish() {
        if (!adAsked && !isFinishing()) {
            adAsked = true;
            if (AdManager.offerOnLeave(this, adT0, () -> super.finish())) return;
        }
        super.finish();
    }


    private Kit k;
    private LinearLayout root;

    private static String tr(String ps, String fa, String en, String ur, String ar) {
        switch (L.lang) {
            case L.EN: return en;
            case L.PS: return ps;
            case L.UR: return ur;
            case L.AR: return ar;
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
        TextView t = k.title(L.t("sal_t"), 26, 0xFFFFF0B0);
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
        c.addView(head(tr("ذکر چې په دې لمانځه کې وایې", "ذکری که در این نماز گفته می‌شود", "The dhikr said in this prayer",
                "وہ ذکر جو اس نماز میں پڑھا جاتا ہے", "الذكر الذي يُقال في هذه الصلاة")));
        TextView z = k.arabic("سُبْحَانَ اللَّهِ، وَالْحَمْدُ لِلَّهِ،\nوَلَا إِلَٰهَ إِلَّا اللَّهُ، وَاللَّهُ أَكْبَرُ", 24, Theme.dark && Theme.glass ? 0xFFFFF0B0 : Kit.DARK);
        z.setGravity(Gravity.CENTER);
        z.setLineSpacing(k.dp(6), 1f);
        c.addView(z);
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER);
        row.setPadding(0, k.dp(10), 0, 0);
        String[] bs = {tr("۷۵ ځله په رکعت", "۷۵ بار در رکعت", "75 per rak'a", "۷۵ بار فی رکعت", "٧٥ مرة في الركعة"),
                tr("۳۰۰ ټول", "۳۰۰ مجموع", "300 total", "۳۰۰ کل", "٣٠٠ المجموع"),
                tr("۴ رکعته", "۴ رکعت", "4 rak'as", "۴ رکعت", "٤ ركعات")};
        float[] w = {1.45f, 1f, 1f};
        for (int i = 0; i < 3; i++) {
            TextView p = pill(bs[i]);
            p.setTextSize(11.5f);
            p.setMaxLines(1);
            p.setGravity(Gravity.CENTER);
            p.setPadding(k.dp(6), k.dp(4), k.dp(6), k.dp(6));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, w[i]);
            lp.setMargins(k.dp(3), 0, k.dp(3), 0);
            row.addView(p, lp);
        }
        c.addView(row, k.matchWrap());
    }

    private void virtueCard() {
        LinearLayout c = card();
        c.addView(head(tr("فضیلت", "فضیلت", "Virtue", "فضیلت", "الفضل")));
        final String full = tr(
                "• د دې لمانځه په کولو د انسان مخکېني، وروستني، نوي، زاړه، کوچني، لوی، ښکاره او پټ ټول ګناهونه بخښل کېږي.\n"
                + "• نبي کریم ﷺ دا لمونځ خپل کاکا عباس رضي الله عنه ته ښودلی و، او ورته ویې ویل: که وکولای شې هره ورځ یې وکړه، که نه هره اوونۍ، که نه هر کال، او که نه په ټول ژوند کې یو ځل.\n"
                + "• د غم، تکلیف او سختۍ پر مهال دا لمونځ ډېر ګټور دی. ابو عثمان راهدي رحمه الله ویلي چې ما د دې په څېر بل ګټور عمل نه دی لیدلی.\n"
                + "• دا لمونځ د شپې د تهجد پر مهال، یا د ورځې په هر وخت کې، له مکروهو وختونو پرته، کېدای شي.",
                "• با خواندن این نماز همهٔ گناهان انسان — پیشین و پسین، کهنه و نو، کوچک و بزرگ، آشکار و پنهان — آمرزیده می‌شود.\n"
                + "• پیامبر اکرم ﷺ این نماز را به عموی خود عباس رضی الله عنه آموخت و فرمود: اگر توانستی هر روز آن را بخوان، وگرنه هر هفته، وگرنه هر سال، وگرنه یک بار در عمر.\n"
                + "• در هنگام غم و سختی بسیار سودمند است. ابوعثمان راهدی رحمه الله گفته است عملی مانند آن ندیده است.\n"
                + "• در شب هنگام تهجد، یا هر وقت روز، به‌جز اوقات مکروه، خوانده می‌شود.",
                "• All sins are forgiven for the one who prays it: earlier and later, old and new, small and great, hidden and open.\n"
                + "• The Prophet ﷺ taught it to his uncle Abbas (may Allah be pleased with him) and said: pray it daily if you can; if not, weekly; if not, yearly; if not, once in a lifetime.\n"
                + "• It is very beneficial in times of grief and hardship. Abu Uthman Rahidi (may Allah have mercy on him) said he had seen no deed as beneficial.\n"
                + "• It may be prayed at night (tahajjud) or at any time of the day except the disliked times.",
                "• اس نماز کو پڑھنے سے انسان کے تمام گناہ — اگلے پچھلے، پرانے نئے، چھوٹے بڑے، ظاہر اور پوشیدہ — معاف ہو جاتے ہیں۔\n"
                + "• نبی کریم ﷺ نے یہ نماز اپنے چچا حضرت عباس رضی اللہ عنہ کو سکھائی اور فرمایا: اگر ہو سکے تو روزانہ پڑھو، ورنہ ہر ہفتے، ورنہ ہر سال، ورنہ عمر میں ایک بار۔\n"
                + "• غم، تکلیف اور سختی کے وقت یہ نماز بہت مفید ہے۔ ابو عثمان راہدی رحمہ اللہ فرماتے ہیں کہ میں نے اس جیسا مفید عمل نہیں دیکھا۔\n"
                + "• یہ نماز رات کو تہجد کے وقت، یا دن میں کسی بھی وقت، مکروہ اوقات کے سوا، پڑھی جا سکتی ہے۔",
                "• من صلّاها غُفرت له جميع ذنوبه: أولها وآخرها، قديمها وحديثها، صغيرها وكبيرها، سرّها وعلانيتها.\n"
                + "• علّمها النبي ﷺ عمَّه العباس رضي الله عنه وقال له: صلِّها كل يوم إن استطعت، فإن لم تستطع ففي كل جمعة، فإن لم تستطع ففي كل سنة، فإن لم تستطع ففي عمرك مرة.\n"
                + "• وهي نافعة جدًّا وقت الهمّ والشدة. قال أبو عثمان الراهدي رحمه الله: ما رأيت في مثل هذه الأوقات عملًا أنفع منها.\n"
                + "• تُصلّى في قيام الليل (التهجد) أو في أي وقت من النهار غير أوقات الكراهة.");
        final TextView t = body(full);
        t.setMaxLines(3);
        t.setEllipsize(TextUtils.TruncateAt.END);
        c.addView(t);
        final String moreT = tr("نور وګوره ▾", "بیشتر ▾", "Read more ▾", "مزید دیکھیں ▾", "عرض المزيد ▾");
        final String lessT = tr("لنډ کړه ▴", "کمتر ▴", "Show less ▴", "کم کریں ▴", "عرض أقل ▴");
        final TextView more = pill(moreT);
        LinearLayout.LayoutParams ml = new LinearLayout.LayoutParams(-2, -2);
        ml.topMargin = k.dp(8);
        more.setOnClickListener(v -> {
            boolean open = t.getMaxLines() > 3;
            t.setMaxLines(open ? 3 : 100);
            t.setEllipsize(open ? TextUtils.TruncateAt.END : null);
            more.setText(open ? moreT : lessT);
        });
        c.addView(more, ml);
    }

    private void stepsCard() {
        LinearLayout c = card();
        c.addView(head(tr("یو رکعت ګام په ګام", "یک رکعت گام به گام", "One rak'a step by step", "ایک رکعت قدم بہ قدم", "ركعة واحدة خطوة بخطوة")));
        int[] figs = {R.drawable.sal_qiyam, R.drawable.sal_qira, R.drawable.sal_ruku, R.drawable.sal_qawma, R.drawable.sal_sajda1, R.drawable.sal_jalsa, R.drawable.sal_sajda1};
        int[] cnt = {15, 10, 10, 10, 10, 10, 10};
        String[] ti = {
                tr("قیام: تکبیر او ثنا", "قیام: تکبیر و ثنا", "Standing: takbir and thana", "قیام: تکبیر اور ثنا", "القيام: التكبير والثناء"),
                tr("فاتحه او سورت", "فاتحه و سوره", "Fatiha and a surah", "فاتحہ اور سورت", "الفاتحة وسورة"),
                tr("رکوع", "رکوع", "Ruku", "رکوع", "الركوع"),
                tr("قومه (له رکوع نه پاڅېدل)", "قومه (برخاستن از رکوع)", "Qawma (rising from ruku)", "قومہ (رکوع سے اٹھنا)", "الاعتدال (الرفع من الركوع)"),
                tr("لومړۍ سجده", "سجدهٔ اول", "First sujood", "پہلا سجدہ", "السجدة الأولى"),
                tr("د دوو سجدو ترمنځ ناسته", "نشستن میان دو سجده", "Sitting between the sujood", "دو سجدوں کے درمیان بیٹھنا", "الجلوس بين السجدتين"),
                tr("دویمه سجده", "سجدهٔ دوم", "Second sujood", "دوسرا سجدہ", "السجدة الثانية")};
        String[] sa = {
                tr("«الله اکبر» او «سبحانک اللهم…» وروسته:", "«الله اکبر» و «سبحانک اللهم…» سپس:", "\"Allahu akbar\" and \"Subhanaka Allahumma…\", then:", "«اللہ اکبر» اور «سبحانک اللہم…» کے بعد:", "«الله أكبر» ثم «سبحانك اللهم وبحمدك…» وبعدها:"),
                tr("اعوذ، بسم الله، الحمد او یو سورت وروسته:", "اعوذ، بسم الله، الحمد و یک سوره، سپس:", "A'udhu, Bismillah, Al-Fatiha and a surah, then:", "اعوذ، بسم اللہ، الحمد اور ایک سورت کے بعد:", "بعد الاستعاذة والبسملة والفاتحة وسورة:"),
                tr("«سبحان ربي العظيم» درې ځله (یا طاق ځله)، بیا:", "«سبحان ربي العظيم» سه بار، سپس:", "\"Subhana rabbiyal-azim\" 3 times, then:", "«سبحان ربی العظیم» تین بار، پھر:", "«سبحان ربي العظيم» ثلاثًا، ثم:"),
                tr("«سمع الله لمن حمده، ربنا لك الحمد» وروسته:", "«سمع الله لمن حمده، ربنا لك الحمد» سپس:", "\"Sami'a Allahu liman hamidah, Rabbana lakal-hamd\", then:", "«سمع اللہ لمن حمدہ، ربنا لک الحمد» کے بعد:", "«سمع الله لمن حمده، ربنا ولك الحمد» ثم:"),
                tr("«سبحان ربي الأعلى» درې ځله (یا طاق ځله)، بیا:", "«سبحان ربي الأعلى» سه بار، سپس:", "\"Subhana rabbiyal-a'la\" 3 times, then:", "«سبحان ربی الاعلیٰ» تین بار، پھر:", "«سبحان ربي الأعلى» ثلاثًا، ثم:"),
                tr("دلته هم:", "اینجا هم:", "Here too:", "یہاں بھی:", "وهنا أيضًا:"),
                tr("«سبحان ربي الأعلى» درې ځله (یا طاق ځله)، بیا:", "«سبحان ربي الأعلى» سه بار، سپس:", "\"Subhana rabbiyal-a'la\" 3 times, then:", "«سبحان ربی الاعلیٰ» تین بار، پھر:", "«سبحان ربي الأعلى» ثلاثًا، ثم:")};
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
        tx.addView(k.title(title, 15, ink()));
        TextView s = k.text(says, 12.5f, sub());
        s.setLineSpacing(k.dp(2), 1f);
        tx.addView(s);
        String num = L.num(count);
        TextView p = pill(tr(num + " ځله ذکر", num + " بار ذکر", num + " times dhikr", num + " بار ذکر", num + (count == 10 ? " مرات ذكر" : " مرة ذكر")));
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
                {"75", tr("په یو رکعت کې", "در هر رکعت", "per rak'a", "فی رکعت", "في الركعة")},
                {"4", tr("رکعته", "رکعت", "rak'as", "رکعت", "ركعات")},
                {"300", tr("ټول ځله", "مجموع", "total", "کل بار", "المجموع")}};
        for (String[] x : d) {
            LinearLayout col = new LinearLayout(this);
            col.setOrientation(LinearLayout.VERTICAL);
            col.setGravity(Gravity.CENTER);
            col.addView(k.title(L.num(Integer.parseInt(x[0])), 24, 0xFFFFE27A));
            TextView lb = k.strong(x[1], 12.5f, 0xFFFFF0B0);
            lb.setGravity(Gravity.CENTER);
            col.addView(lb);
            row.addView(col, new LinearLayout.LayoutParams(0, -2, 1f));
        }
        c.addView(row, k.matchWrap());
    }

    private void otherCard() {
        LinearLayout c = card();
        c.addView(head(tr("نور رکعتونه", "رکعت‌های دیگر", "The other rak'as", "باقی رکعتیں", "بقية الركعات")));
        c.addView(body(tr(
                "د دویم، درېیم او څلورم رکعت ترتیب هم همدا دی. یوازې یو توپیر لري: د هر رکعت په پیل کې، له بسم الله او فاتحې مخکې، لومړی ۱۵ ځله ذکر وایې (ثنا یوازې په لومړي رکعت کې وي).",
                "ترتیب رکعت دوم، سوم و چهارم هم همین است. فقط یک تفاوت دارد: در آغاز هر رکعت، پیش از بسم الله و فاتحه، ابتدا ۱۵ بار ذکر گفته می‌شود (ثنا فقط در رکعت اول است).",
                "Rak'as 2, 3 and 4 follow the same order, with one difference: at the start of each rak'a, before Bismillah and Fatiha, say the dhikr 15 times first (thana is only in the first rak'a).",
                "دوسری، تیسری اور چوتھی رکعت کی ترتیب بھی یہی ہے، صرف ایک فرق ہے: ہر رکعت کے شروع میں، بسم اللہ اور فاتحہ سے پہلے، پہلے ۱۵ بار ذکر پڑھا جاتا ہے (ثنا صرف پہلی رکعت میں ہے)۔",
                "ترتيب الركعة الثانية والثالثة والرابعة كذلك، مع فرق واحد: في أول كل ركعة، قبل البسملة والفاتحة، تقول الذكر ١٥ مرة أولًا (والثناء في الركعة الأولى فقط).")));
    }

    private void endCard() {
        LinearLayout c = card();
        c.addView(head(tr("ناسته او سلام", "نشستن و سلام", "Sitting and salam", "قعدہ اور سلام", "الجلوس والتسليم")));
        c.addView(body(tr(
                "نیت د ټولو څلورو رکعتو لپاره یو ځل کېږي. د دویم رکعت په ناسته کې یوازې تشهد تر «عبده ورسوله» پورې وایې او بیا پاڅېږې. د څلورم رکعت په پای کې بشپړ تشهد، درود، «ربنا آتنا في الدنيا حسنة…» او دواړو خواوو ته سلام وایې.",
                "نیت برای هر چهار رکعت یک بار است. در نشستن رکعت دوم فقط تشهد تا «عبده ورسوله» خوانده می‌شود و سپس برمی‌خیزی. در پایان رکعت چهارم تشهد کامل، درود، «ربنا آتنا فی الدنیا حسنة…» و سلام به هر دو طرف گفته می‌شود.",
                "One niyyah covers all four rak'as. In the sitting after rak'a 2, say the tashahhud only up to \"abduhu wa rasuluh\", then stand. At the end of rak'a 4: the full tashahhud, durood, \"Rabbana atina…\" and salam to both sides.",
                "نیت چاروں رکعتوں کی ایک ہی ہے۔ دوسری رکعت کے قعدے میں صرف تشہد «عبدہ و رسولہ» تک پڑھ کر کھڑے ہو جائیں۔ چوتھی رکعت کے آخر میں پورا تشہد، درود، «ربنا آتنا فی الدنیا حسنۃ…» اور دونوں طرف سلام۔",
                "النية واحدة للركعات الأربع. في الجلوس بعد الركعة الثانية تقرأ التشهد إلى «عبده ورسوله» ثم تقوم. وفي آخر الركعة الرابعة: التشهد كاملًا والصلاة الإبراهيمية و«ربنا آتنا في الدنيا حسنة…» ثم التسليم عن اليمين والشمال.")));
    }

    private void sourceCard() {
        LinearLayout c = card();
        c.addView(head(tr("سرچینه", "منبع", "Source", "ماخذ", "المصدر")));
        c.addView(body(tr(
                "د ترمذي روایت له عبدالله بن مبارک نه، چې د مدرسو له متنونو سره پرتله شوی دی. د دې حدیث د سند په اړه د عالمانو ترمنځ اختلاف دی. له عمل نه مخکې له خپل عالم نه وپوښتئ.",
                "روایت ترمذی از عبدالله بن مبارک، که با متن‌های مدارس مقایسه شده است. علما دربارهٔ سند این حدیث اختلاف دارند. پیش از عمل از عالم خود بپرسید.",
                "Narration of al-Tirmidhi from Abdullah ibn al-Mubarak, compared with madrasa texts. Scholars differ on the chain of this hadith. Ask your own scholar before acting on it.",
                "ترمذی کی روایت عبداللہ بن مبارک سے، مدارس کے متون سے ملا کر۔ اس حدیث کی سند میں علما کا اختلاف ہے۔ عمل سے پہلے اپنے عالم سے پوچھ لیں۔",
                "رواية الترمذي عن عبد الله بن المبارك، قوبلت بنصوص المدارس. في سند هذا الحديث خلاف بين العلماء. فاسأل عالمك قبل العمل.")));
    }
}
