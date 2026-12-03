package com.example.scheduleapp.fragments;

import android.content.res.ColorStateList;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.example.scheduleapp.BasicUtils;
import com.example.scheduleapp.Classes.Day;
import com.example.scheduleapp.Classes.Lesson;
import com.example.scheduleapp.MainActivity;
import com.example.scheduleapp.R;
import com.example.scheduleapp.ScheduleUtils;

import java.time.LocalDate;
import java.time.MonthDay;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

public class DayFragment extends Fragment {

    MainActivity mainActivity;
    ScheduleUtils scheduleUtils;
    BasicUtils basicUtils;
    LinearLayout linearLayout;
    ImageView headerUpdateButton;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_day, container, false);
    }
    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        mainActivity = ((MainActivity) requireActivity());
        scheduleUtils = mainActivity.scheduleUtils;
        basicUtils = mainActivity.basicUtils;
        linearLayout = view.findViewById(R.id.days_container);
        headerUpdateButton = mainActivity.headerUpdateButton;
        headerUpdateButton.setOnClickListener(ignored -> {
            render();
            headerUpdateButton.setRotation(0);
            headerUpdateButton.animate().setDuration(350).rotationBy(360).start();
        });
        render();
    }


    /// Сильно оптимизированный рендер благодаря recyclerView
    private void render(){
        mainActivity.setVisibleOfLoadingIndicator(true);
        linearLayout.removeAllViews();
        AtomicReference<List<Day>> days = new AtomicReference<>(new ArrayList<>());
        new Thread(()->{
            days.set(scheduleUtils.getScheduleInClasses(mainActivity.sp));
            mainActivity.runOnUiThread(()->{
                Day day = null;
                DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd.MM");
                LocalDate today = LocalDate.now();
                long min = Long.MAX_VALUE;
                for (Day _day : days.get()){
                    LocalDate target = MonthDay.parse(_day.date, formatter).atYear(today.getYear());
                    long between = Math.abs(ChronoUnit.DAYS.between(today,target));
                    if(between<min){
                        day = _day;
                        min = between;
                    }
                }
                if (day == null){
                    mainActivity.setVisibleOfLoadingIndicator(false);
                    return;
                }

                LinearLayout includeDay = (LinearLayout) View.inflate(mainActivity,R.layout.include_day,linearLayout);
                LinearLayout lessonsContainer = includeDay.findViewById(R.id.lesson_container);
                TextView weekDay = includeDay.findViewById(R.id.weekday);
                TextView date = includeDay.findViewById(R.id.date);
                TextView even = includeDay.findViewById(R.id.even);

                if (day.weekDay.isEmpty()) {
                    weekDay.setVisibility(View.GONE);
                } else weekDay.setText(day.weekDay);

                if (day.date.isEmpty()) {
                    date.setVisibility(View.GONE);
                } else date.setText(day.date);

                if (day.even.isEmpty()) {
                    even.setVisibility(View.GONE);
                } else even.setText(day.even);

                for(Lesson lesson : day.lessons){
                    basicUtils.createLessonView(mainActivity,lesson,lessonsContainer,this::render);
                }

                mainActivity.setVisibleOfLoadingIndicator(false);
                onResume();
            });
        }).start();
    }

    @Override
    public void onResume() {
        super.onResume();
        if(mainActivity != null && mainActivity.basicUtils != null && linearLayout != null) {
            int daysCount = linearLayout.getChildCount();
            for (int i = 0; i < daysCount; i++) {
                LinearLayout dayLL = (LinearLayout) linearLayout.getChildAt(i);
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