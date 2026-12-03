package com.example.scheduleapp.fragments;

import android.content.res.ColorStateList;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.example.scheduleapp.BasicUtils;
import com.example.scheduleapp.Classes;
import com.example.scheduleapp.Classes.Day;
import com.example.scheduleapp.MainActivity;
import com.example.scheduleapp.R;
import com.example.scheduleapp.ScheduleUtils;

import java.time.LocalDate;
import java.time.MonthDay;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import java.util.zip.Inflater;

public class WeekFragment extends Fragment {
    private LinearLayout daysContainer;
    private ScrollView scrollDayContainer;
//    private AdapterRecyclerViewSchedule adapter;
    private ScheduleUtils scheduleUtils;
    private BasicUtils basicUtils;
    private MainActivity mainActivity;
    private ImageView headerUpdateButton;
    private LayoutInflater inflater;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        this.inflater = inflater;
        return inflater.inflate(R.layout.fragment_week, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        mainActivity = ((MainActivity) requireActivity());
        scheduleUtils = mainActivity.scheduleUtils;
        basicUtils = mainActivity.basicUtils;
        daysContainer = view.findViewById(R.id.days_container);
        scrollDayContainer = view.findViewById(R.id.scroll_day_container);
        headerUpdateButton = mainActivity.headerUpdateButton;
        headerUpdateButton.setOnClickListener(ignored -> {
            render();
            headerUpdateButton.setRotation(0);
            headerUpdateButton.animate().setDuration(350).rotationBy(360).start();
        });
        render();
    }

    private void render(){
        mainActivity.setVisibleOfLoadingIndicator(true);
        daysContainer.removeAllViews();
        AtomicReference<List<Day>> days = new AtomicReference<>(new ArrayList<>());
        LocalDate today = LocalDate.now();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd.MM");
        new Thread(()-> {
            List<Day> listDays = scheduleUtils.getScheduleInClasses(mainActivity.sp);
            listDays.sort(Comparator.comparing(day -> resolveDate(day.date, formatter, today)));

            days.set(listDays);
            mainActivity.runOnUiThread(()->{
                LinearLayout _day = null;
                LocalDate last_target = null;
                long min = Long.MAX_VALUE;
                for (Day day : days.get()){
                    LinearLayout includeDay = (LinearLayout) inflater.inflate(
                            R.layout.include_day,
                            daysContainer,
                            false);
                    LinearLayout lessonsContainer = includeDay.findViewById(R.id.lesson_container);
                    TextView weekDay = includeDay.findViewById(R.id.weekday);
                    TextView date = includeDay.findViewById(R.id.date);
                    TextView even = includeDay.findViewById(R.id.even);
                    if (day.weekDay.isEmpty()) weekDay.setVisibility(View.GONE);
                    else weekDay.setText(day.weekDay);
                    if (day.date.isEmpty()) date.setVisibility(View.GONE);
                    else date.setText(day.date);
                    if (day.even.isEmpty()) even.setVisibility(View.GONE);
                    else even.setText(day.even);

                    for(Classes.Lesson lesson : day.lessons){
                        basicUtils.createLessonView(mainActivity, lesson, lessonsContainer, this::render);
                    }
                    LocalDate target = MonthDay.parse(day.date, formatter).atYear(today.getYear());
                    daysContainer.addView(includeDay);
                    long between = Math.abs(ChronoUnit.DAYS.between(today,target));
                    if(between<min){
                        _day = includeDay;
                        min = between;
                    }
                }
                LinearLayout final_day = _day;
                if (final_day != null) scrollDayContainer.post(() -> scrollDayContainer.smoothScrollTo(0, final_day.getTop()));

                mainActivity.setVisibleOfLoadingIndicator(false);
                onResume();
            });
        }).start();
    }

    private LocalDate resolveDate(String dateStr, DateTimeFormatter formatter, LocalDate today) {
        MonthDay md = MonthDay.parse(dateStr, formatter);
        int year = today.getYear();

        // Сейчас конец года (ноябрь-декабрь), а дата в начале года (январь-февраль) -> следующий год
        if (today.getMonthValue() >= 11 && md.getMonthValue() <= 2) {
            year++;
        }
        // Сейчас начало года (январь-февраль), а дата в конце года (ноябрь-декабрь) -> прошлый год
        else if (today.getMonthValue() <= 2 && md.getMonthValue() >= 11) {
            year--;
        }

        return md.atYear(year);
    }

    @Override
    public void onResume() {
        super.onResume();
        if(mainActivity != null && mainActivity.basicUtils != null && daysContainer != null) {
            int daysCount = daysContainer.getChildCount();
            for (int i = 0; i < daysCount; i++) {
                LinearLayout dayLL = (LinearLayout) daysContainer.getChildAt(i);
                LinearLayout lessonContainerLL = dayLL.findViewById(R.id.lesson_container);
                int lessonsCount = lessonContainerLL.getChildCount();
                for (int j = 0; j < lessonsCount; j++) {
                    LinearLayout lessonLL = (LinearLayout) lessonContainerLL.getChildAt(j);
                    String lessonTime = (String) ((TextView) lessonLL.findViewById(R.id.lesson_time)).getText();
                    if (basicUtils.getSystemWeekday().equals( (String) ((TextView) dayLL.findViewById(R.id.weekday)).getText() )
                            && basicUtils.isMiddleTime(lessonTime)) {
                        lessonLL.findViewById(R.id.lesson_cl).setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(mainActivity.getApplicationContext(),R.color.yellow1)));
                        return;
                    }
                }
            }
        }
    }
}