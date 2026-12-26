package com.android.launcher3.qsb;

import android.app.smartspace.SmartspaceConfig;
import android.app.smartspace.SmartspaceManager;
import android.app.smartspace.SmartspaceSession;
import android.app.smartspace.SmartspaceTarget;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.drawable.Icon;
import android.net.Uri;
import android.text.TextUtils;
import android.text.format.DateFormat;
import android.util.AttributeSet;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.android.launcher3.R;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class AtAGlanceView extends LinearLayout {

    private TextView mDateView;
    private LinearLayout mSubtitleRow;
    private ImageView mIconView;
    private TextView mSubtitleView;
    private SmartspaceSession mSmartspaceSession;

    private final BroadcastReceiver mTimeReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
        updateDate();
        }
    };

    public AtAGlanceView(Context context) {
        this(context, null);
    }

    public AtAGlanceView(Context context, AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public AtAGlanceView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
    }

    @Override
    protected void onFinishInflate() {
        super.onFinishInflate();
        mDateView = findViewById(R.id.at_a_glance_date);
        mSubtitleRow = findViewById(R.id.at_a_glance_subtitle_row);
        mIconView = findViewById(R.id.at_a_glance_icon);
        mSubtitleView = findViewById(R.id.at_a_glance_subtitle);

        mDateView.setOnClickListener(v -> openCalendar());
        mSubtitleRow.setOnClickListener(v -> openWeather());

        updateDate();
        mSubtitleView.setText("");
        mSubtitleRow.setVisibility(View.VISIBLE);
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        IntentFilter filter = new IntentFilter();
        filter.addAction(Intent.ACTION_TIME_TICK);
        filter.addAction(Intent.ACTION_TIME_CHANGED);
        filter.addAction(Intent.ACTION_DATE_CHANGED);
        filter.addAction(Intent.ACTION_TIMEZONE_CHANGED);
        getContext().registerReceiver(mTimeReceiver, filter, Context.RECEIVER_NOT_EXPORTED);
        updateDate();
        startSmartspace();
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        try {
            getContext().unregisterReceiver(mTimeReceiver);
        } catch (Exception ignored) {
        }
        stopSmartspace();
    }

    @Override
    protected void onWindowVisibilityChanged(int visibility) {
        super.onWindowVisibilityChanged(visibility);
        if (visibility == View.VISIBLE && mSmartspaceSession != null) {
            updateDate();
            try {
                mSmartspaceSession.requestSmartspaceUpdate();
            } catch (Throwable ignored) {
            }
        }
    }

    private void updateDate() {
        if (mDateView == null) return;
        Locale locale = Locale.getDefault();
        String pattern = DateFormat.getBestDateTimePattern(locale, "EEEMMMd");
        SimpleDateFormat sdf = new SimpleDateFormat(pattern, locale);
        String formatted = sdf.format(new Date());
        if (!formatted.isEmpty()) {
            formatted = formatted.substring(0, 1).toUpperCase(locale) + formatted.substring(1);
        }
        mDateView.setText(formatted);
    }

    private void startSmartspace() {
        try {
            SmartspaceManager sm = getContext().getSystemService(SmartspaceManager.class);
            if (sm == null) return;
            SmartspaceConfig config = new SmartspaceConfig.Builder(getContext(), "home").build();
            mSmartspaceSession = sm.createSmartspaceSession(config);
            mSmartspaceSession.addOnTargetsAvailableListener(
                    getContext().getMainExecutor(), this::onTargetsAvailable);
            mSmartspaceSession.requestSmartspaceUpdate();
        } catch (Throwable ignored) {
        }
    }

    private void stopSmartspace() {
        if (mSmartspaceSession != null) {
            try {
                mSmartspaceSession.close();
            } catch (Throwable ignored) {
            }
            mSmartspaceSession = null;
        }
    }

    private void onTargetsAvailable(List<SmartspaceTarget> targets) {
        if (targets == null || targets.isEmpty()) return;
        for (SmartspaceTarget target : targets) {
            if (target.getHeaderAction() != null) {
                CharSequence title = target.getHeaderAction().getTitle();
                CharSequence subtitle = target.getHeaderAction().getSubtitle();
                Icon icon = target.getHeaderAction().getIcon();
                if (!TextUtils.isEmpty(title) || !TextUtils.isEmpty(subtitle)) {
                    CharSequence display = !TextUtils.isEmpty(subtitle) ? subtitle : title;
                    mSubtitleView.setText(display);
                    if (icon != null) {
                        mIconView.setImageIcon(icon);
                    }
                    mSubtitleRow.setVisibility(View.VISIBLE);
                    return;
                }
            }
        }
    }

    private void openCalendar() {
        try {
            Intent intent = Intent.makeMainSelectorActivity(
                    Intent.ACTION_MAIN, Intent.CATEGORY_APP_CALENDAR);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            getContext().startActivity(intent);
        } catch (Exception ignored) {
        }
    }

    private void openWeather() {
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW,
                    Uri.parse("dynact://velour/weather/ProxyActivity"));
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            getContext().startActivity(intent);
        } catch (Exception e) {
            try {
                Intent web = new Intent(Intent.ACTION_VIEW,
                        Uri.parse("https://google.com"));
                web.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                getContext().startActivity(web);
            } catch (Exception ignored) {
            }
        }
    }
}
