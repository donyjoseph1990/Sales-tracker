package com.salestracker.showroom;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.Calendar;
import java.util.Locale;

public class UiKit {

    public final boolean dark;

    // Surface & Text Tokens — calibrated to match Safety-PRO (50669.jpg) dark Material 3
    public final int bg;
    public final int card;
    public final int surfaceAlt;
    public final int navBg;
    public final int navPill;
    public final int border;
    public final int textPrimary;
    public final int textSecondary;
    public final int pillFilledBg;
    public final int pillFilledFg;
    public final int pillOutlineStroke;
    public final int ripple;

    // Semantic Tonal Status Tokens
    public final int okBg;
    public final int okFg;
    public final int warnBg;
    public final int warnFg;
    public final int errBg;
    public final int errFg;
    public final int infoBg;
    public final int infoFg;
    public final int mutedBg;
    public final int mutedFg;
    public final int accentBlue;

    public UiKit(boolean dark) {
        this.dark = dark;
        if (dark) {
            bg = Color.parseColor("#0E1117");
            card = Color.parseColor("#1C212A");
            surfaceAlt = Color.parseColor("#242B37");
            navBg = Color.parseColor("#171B22");
            navPill = Color.parseColor("#2D3646");
            border = Color.parseColor("#2E3746");
            textPrimary = Color.parseColor("#F2F5FA");
            textSecondary = Color.parseColor("#9BA6B8");
            pillFilledBg = Color.parseColor("#E3E8F0");
            pillFilledFg = Color.parseColor("#11161F");
            pillOutlineStroke = Color.parseColor("#5C687A");
            ripple = Color.parseColor("#33FFFFFF");
            okBg = Color.parseColor("#183A29");
            okFg = Color.parseColor("#7BE0A8");
            warnBg = Color.parseColor("#3F2E12");
            warnFg = Color.parseColor("#FFD27D");
            errBg = Color.parseColor("#471E1F");
            errFg = Color.parseColor("#FFAAA3");
            infoBg = Color.parseColor("#1A3352");
            infoFg = Color.parseColor("#A4C9FF");
            mutedBg = Color.parseColor("#28303D");
            mutedFg = Color.parseColor("#B5C0D0");
            accentBlue = Color.parseColor("#8AC4FF");
        } else {
            bg = Color.parseColor("#F4F6FA");
            card = Color.parseColor("#FFFFFF");
            surfaceAlt = Color.parseColor("#EDF1F7");
            navBg = Color.parseColor("#FFFFFF");
            navPill = Color.parseColor("#D8E6FA");
            border = Color.parseColor("#D3DBE6");
            textPrimary = Color.parseColor("#141B24");
            textSecondary = Color.parseColor("#556274");
            pillFilledBg = Color.parseColor("#182538");
            pillFilledFg = Color.parseColor("#FFFFFF");
            pillOutlineStroke = Color.parseColor("#7C8AA0");
            ripple = Color.parseColor("#22000000");
            okBg = Color.parseColor("#D7F3E3");
            okFg = Color.parseColor("#0E5A35");
            warnBg = Color.parseColor("#FFF0CC");
            warnFg = Color.parseColor("#7A4B00");
            errBg = Color.parseColor("#FDE4E1");
            errFg = Color.parseColor("#8C1D18");
            infoBg = Color.parseColor("#DCEBFF");
            infoFg = Color.parseColor("#12488A");
            mutedBg = Color.parseColor("#E6EAF0");
            mutedFg = Color.parseColor("#4B5768");
            accentBlue = Color.parseColor("#1B4D89");
        }
    }

    public static int dp(Context ctx, float v) {
        return Math.round(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, v, ctx.getResources().getDisplayMetrics()));
    }

    public GradientDrawable roundRect(Context ctx, int fillColor, float radiusDp, int strokeColor, float strokeDp) {
        GradientDrawable gd = new GradientDrawable();
        gd.setShape(GradientDrawable.RECTANGLE);
        gd.setColor(fillColor);
        gd.setCornerRadius(dp(ctx, radiusDp));
        if (strokeDp > 0f && strokeColor != 0) {
            gd.setStroke(dp(ctx, strokeDp), strokeColor);
        }
        return gd;
    }

    public RippleDrawable rippleRound(Context ctx, int fillColor, float radiusDp, int strokeColor, float strokeDp) {
        GradientDrawable content = roundRect(ctx, fillColor, radiusDp, strokeColor, strokeDp);
        GradientDrawable mask = roundRect(ctx, Color.WHITE, radiusDp, 0, 0);
        return new RippleDrawable(ColorStateList.valueOf(ripple), content, mask);
    }

    public TextView text(Context ctx, String str, float sp, int color, boolean bold) {
        TextView tv = new TextView(ctx);
        tv.setText(str == null ? "" : str);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        tv.setTextColor(color);
        if (bold) {
            tv.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        }
        return tv;
    }

    public TextView filledPill(Context ctx, String label, View.OnClickListener click) {
        TextView tv = text(ctx, label, 13.5f, pillFilledFg, true);
        tv.setGravity(Gravity.CENTER);
        tv.setPadding(dp(ctx, 18), dp(ctx, 10), dp(ctx, 18), dp(ctx, 10));
        tv.setBackground(rippleRound(ctx, pillFilledBg, 999f, 0, 0));
        tv.setOnClickListener(click);
        return tv;
    }

    public TextView outlinedPill(Context ctx, String label, View.OnClickListener click) {
        TextView tv = text(ctx, label, 13.5f, textPrimary, true);
        tv.setGravity(Gravity.CENTER);
        tv.setPadding(dp(ctx, 16), dp(ctx, 10), dp(ctx, 16), dp(ctx, 10));
        tv.setBackground(rippleRound(ctx, Color.TRANSPARENT, 999f, pillOutlineStroke, 1.2f));
        tv.setOnClickListener(click);
        return tv;
    }

    public TextView badge(Context ctx, String label, int bgColor, int fgColor) {
        TextView tv = text(ctx, label, 11f, fgColor, true);
        tv.setPadding(dp(ctx, 9), dp(ctx, 4), dp(ctx, 9), dp(ctx, 4));
        tv.setBackground(roundRect(ctx, bgColor, 999f, 0, 0));
        return tv;
    }

    public int[] statusColors(String status) {
        if ("Hot".equalsIgnoreCase(status)) return new int[]{errBg, errFg};
        if ("Warm".equalsIgnoreCase(status)) return new int[]{warnBg, warnFg};
        if ("Cold".equalsIgnoreCase(status)) return new int[]{infoBg, infoFg};
        if ("Booked".equalsIgnoreCase(status)) return new int[]{infoBg, accentBlue};
        if ("Delivered".equalsIgnoreCase(status)) return new int[]{okBg, okFg};
        return new int[]{mutedBg, mutedFg};
    }

    public LinearLayout card(Context ctx, float padDp) {
        LinearLayout ll = new LinearLayout(ctx);
        ll.setOrientation(LinearLayout.VERTICAL);
        int p = dp(ctx, padDp);
        ll.setPadding(p, p, p, p);
        ll.setBackground(roundRect(ctx, card, 16f, border, 0.8f));
        return ll;
    }

    public static LinearLayout.LayoutParams lp(int w, int h, int l, int t, int r, int b) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w, h);
        p.setMargins(l, t, r, b);
        return p;
    }

    public static String todayIso() {
        Calendar c = Calendar.getInstance();
        return String.format(Locale.US, "%04d-%02d-%02d",
                c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH));
    }

    public static String addDaysIso(String baseIso, int days) {
        Calendar c = parseIso(baseIso);
        c.add(Calendar.DAY_OF_MONTH, days);
        return String.format(Locale.US, "%04d-%02d-%02d",
                c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH));
    }

    public static Calendar parseIso(String str) {
        Calendar c = Calendar.getInstance();
        if (str != null && str.length() >= 10) {
            try {
                String[] parts = str.split("-");
                if (parts.length == 3) {
                    int y = Integer.parseInt(parts[0]);
                    int m = Integer.parseInt(parts[1]) - 1;
                    int d = Integer.parseInt(parts[2]);
                    c.set(y, m, d, 0, 0, 0);
                    c.set(Calendar.MILLISECOND, 0);
                    return c;
                }
            } catch (Exception ignored) {}
        }
        return c;
    }

    public static String formatDate(String iso) {
        if (iso == null || iso.trim().isEmpty()) return "Not set";
        try {
            String[] p = iso.split("-");
            if (p.length == 3) {
                String[] months = {"Jan", "Feb", "Mar", "Apr", "May", "Jun",
                        "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"};
                int m = Integer.parseInt(p[1]) - 1;
                int d = Integer.parseInt(p[2]);
                if (m >= 0 && m < 12) {
                    return String.format(Locale.US, "%02d %s %s", d, months[m], p[0]);
                }
            }
        } catch (Exception ignored) {}
        return iso;
    }

    public static String dueKind(Enquiry e) {
        if ("Delivered".equalsIgnoreCase(e.status) || "Lost".equalsIgnoreCase(e.status)) {
            return "closed";
        }
        if (e.nextFollowUpDate == null || e.nextFollowUpDate.trim().isEmpty()) {
            return "unset";
        }
        String t = todayIso();
        int cmp = e.nextFollowUpDate.compareTo(t);
        if (cmp < 0) return "overdue";
        if (cmp == 0) return "today";
        return "upcoming";
    }

    public static String formatMoney(long amount, String currency) {
        String s = String.valueOf(Math.max(0L, amount));
        String out;
        if (currency != null && currency.contains("\u20B9")) {
            if (s.length() > 3) {
                String last3 = s.substring(s.length() - 3);
                String rest = s.substring(0, s.length() - 3);
                StringBuilder sb = new StringBuilder();
                int cnt = 0;
                for (int i = rest.length() - 1; i >= 0; i--) {
                    sb.append(rest.charAt(i));
                    cnt++;
                    if (cnt == 2 && i > 0) {
                        sb.append(',');
                        cnt = 0;
                    }
                }
                out = sb.reverse().toString() + "," + last3;
            } else {
                out = s;
            }
        } else {
            StringBuilder sb = new StringBuilder();
            int cnt = 0;
            for (int i = s.length() - 1; i >= 0; i--) {
                sb.append(s.charAt(i));
                cnt++;
                if (cnt == 3 && i > 0) {
                    sb.append(',');
                    cnt = 0;
                }
            }
            out = sb.reverse().toString();
        }
        return (currency == null ? "\u20B9" : currency) + out;
    }

    /* Crisp Material-style Canvas Icons (Zero external vector/library dependencies!) */
    public static class IconView extends View {
        public static final int ICON_HOME = 1;
        public static final int ICON_ENQ = 2;
        public static final int ICON_CAL = 3;
        public static final int ICON_CHECK = 4;
        public static final int ICON_TABLE = 5;
        public static final int ICON_REFRESH = 6;
        public static final int ICON_MORE = 7;

        private final int type;
        private int color;
        private final boolean filled;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();
        private final RectF rf = new RectF();

        public IconView(Context ctx, int type, int color, boolean filled) {
            super(ctx);
            this.type = type;
            this.color = color;
            this.filled = filled;
        }

        public void setColor(int color) {
            this.color = color;
            invalidate();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float w = getWidth();
            float h = getHeight();
            float s = Math.min(w, h);
            float sw = s * 0.088f;
            canvas.save();
            canvas.translate((w - s) / 2f, (h - s) / 2f);
            paint.setColor(color);
            paint.setStrokeWidth(sw);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeJoin(Paint.Join.ROUND);

            switch (type) {
                case ICON_HOME: {
                    path.reset();
                    path.moveTo(s * 0.14f, s * 0.48f);
                    path.lineTo(s * 0.50f, s * 0.16f);
                    path.lineTo(s * 0.86f, s * 0.48f);
                    path.lineTo(s * 0.80f, s * 0.48f);
                    path.lineTo(s * 0.80f, s * 0.84f);
                    path.lineTo(s * 0.58f, s * 0.84f);
                    path.lineTo(s * 0.58f, s * 0.60f);
                    path.lineTo(s * 0.42f, s * 0.60f);
                    path.lineTo(s * 0.42f, s * 0.84f);
                    path.lineTo(s * 0.20f, s * 0.84f);
                    path.lineTo(s * 0.20f, s * 0.48f);
                    path.close();
                    paint.setStyle(filled ? Paint.Style.FILL_AND_STROKE : Paint.Style.STROKE);
                    canvas.drawPath(path, paint);
                    break;
                }
                case ICON_ENQ: {
                    paint.setStyle(filled ? Paint.Style.FILL : Paint.Style.STROKE);
                    canvas.drawCircle(s * 0.50f, s * 0.33f, s * 0.17f, paint);
                    path.reset();
                    rf.set(s * 0.19f, s * 0.58f, s * 0.81f, s * 1.02f);
                    path.addArc(rf, 180f, 180f);
                    if (filled) {
                        path.close();
                        canvas.drawPath(path, paint);
                    } else {
                        canvas.drawPath(path, paint);
                    }
                    break;
                }
                case ICON_CAL: {
                    paint.setStyle(Paint.Style.STROKE);
                    rf.set(s * 0.16f, s * 0.24f, s * 0.84f, s * 0.86f);
                    canvas.drawRoundRect(rf, s * 0.10f, s * 0.10f, paint);
                    canvas.drawLine(s * 0.16f, s * 0.43f, s * 0.84f, s * 0.43f, paint);
                    canvas.drawLine(s * 0.34f, s * 0.14f, s * 0.34f, s * 0.28f, paint);
                    canvas.drawLine(s * 0.66f, s * 0.14f, s * 0.66f, s * 0.28f, paint);
                    paint.setStyle(Paint.Style.FILL);
                    canvas.drawCircle(s * 0.35f, s * 0.59f, s * 0.055f, paint);
                    canvas.drawCircle(s * 0.50f, s * 0.59f, s * 0.055f, paint);
                    canvas.drawCircle(s * 0.65f, s * 0.59f, s * 0.055f, paint);
                    canvas.drawCircle(s * 0.35f, s * 0.73f, s * 0.055f, paint);
                    canvas.drawCircle(s * 0.50f, s * 0.73f, s * 0.055f, paint);
                    break;
                }
                case ICON_CHECK: {
                    paint.setStyle(filled ? Paint.Style.FILL : Paint.Style.STROKE);
                    canvas.drawCircle(s * 0.50f, s * 0.50f, s * 0.34f, paint);
                    if (filled) {
                        paint.setColor(Color.parseColor("#171B22"));
                        paint.setStyle(Paint.Style.STROKE);
                    }
                    path.reset();
                    path.moveTo(s * 0.34f, s * 0.51f);
                    path.lineTo(s * 0.45f, s * 0.63f);
                    path.lineTo(s * 0.68f, s * 0.39f);
                    canvas.drawPath(path, paint);
                    break;
                }
                case ICON_TABLE: {
                    paint.setStyle(Paint.Style.STROKE);
                    rf.set(s * 0.14f, s * 0.20f, s * 0.86f, s * 0.82f);
                    canvas.drawRoundRect(rf, s * 0.08f, s * 0.08f, paint);
                    canvas.drawLine(s * 0.14f, s * 0.40f, s * 0.86f, s * 0.40f, paint);
                    canvas.drawLine(s * 0.14f, s * 0.61f, s * 0.86f, s * 0.61f, paint);
                    canvas.drawLine(s * 0.44f, s * 0.40f, s * 0.44f, s * 0.82f, paint);
                    break;
                }
                case ICON_REFRESH: {
                    paint.setStyle(Paint.Style.STROKE);
                    rf.set(s * 0.20f, s * 0.20f, s * 0.80f, s * 0.80f);
                    canvas.drawArc(rf, 45f, 285f, false, paint);
                    path.reset();
                    path.moveTo(s * 0.72f, s * 0.20f);
                    path.lineTo(s * 0.82f, s * 0.36f);
                    path.lineTo(s * 0.64f, s * 0.38f);
                    canvas.drawPath(path, paint);
                    break;
                }
                case ICON_MORE: {
                    paint.setStyle(Paint.Style.FILL);
                    canvas.drawCircle(s * 0.50f, s * 0.25f, s * 0.075f, paint);
                    canvas.drawCircle(s * 0.50f, s * 0.50f, s * 0.075f, paint);
                    canvas.drawCircle(s * 0.50f, s * 0.75f, s * 0.075f, paint);
                    break;
                }
                default:
                    break;
            }
            canvas.restore();
        }
    }

    /* Native Canvas Donut Chart for EMI Calculator */
    public static class DonutView extends View {
        private long principal = 1;
        private long interest = 0;
        private final int primaryCol;
        private final int interestCol;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rf = new RectF();

        public DonutView(Context ctx, int primaryCol, int interestCol) {
            super(ctx);
            this.primaryCol = primaryCol;
            this.interestCol = interestCol;
        }

        public void setValues(long principal, long interest) {
            this.principal = Math.max(0L, principal);
            this.interest = Math.max(0L, interest);
            invalidate();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float size = Math.min(getWidth(), getHeight());
            float sw = size * 0.16f;
            float pad = sw / 2f + 2f;
            rf.set((getWidth() - size) / 2f + pad, (getHeight() - size) / 2f + pad,
                   (getWidth() + size) / 2f - pad, (getHeight() + size) / 2f - pad);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(sw);
            paint.setStrokeCap(Paint.Cap.BUTT);

            long total = principal + interest;
            if (total <= 0) {
                paint.setColor(Color.parseColor("#353F4E"));
                canvas.drawArc(rf, 0f, 360f, false, paint);
                return;
            }
            float pSweep = (principal * 360f) / total;
            paint.setColor(primaryCol);
            canvas.drawArc(rf, -90f, pSweep, false, paint);
            paint.setColor(interestCol);
            canvas.drawArc(rf, -90f + pSweep, 360f - pSweep, false, paint);
        }
    }
}
