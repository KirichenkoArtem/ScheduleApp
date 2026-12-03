package com.example.scheduleapp.fragments;

import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Adapter;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.TextView;

import com.example.scheduleapp.MainActivity;
import com.example.scheduleapp.R;
import com.example.scheduleapp.ScheduleUtils;

import java.util.Arrays;

public class GroupFragment extends Fragment {

    MainActivity mainActivity;
    TextView select_button;
    AutoCompleteTextView input_view;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_select_group, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        // Устанавливаем всё что надо
        mainActivity = (MainActivity) requireActivity();
        select_button = view.findViewById(R.id.select_button);
        input_view = view.findViewById(R.id.input_view);

        // Работаем с ними
        updateInputAdapter();
        select_button.setVisibility(View.GONE);
        select_button.setOnClickListener(ignored -> {
            mainActivity.goTo("fragment_day");
        });
        input_view.addTextChangedListener(new TextWatcher() {
            @Override
            public void afterTextChanged(Editable editable) {
                if(!input_view.isPerformingCompletion())
                    select_button.setVisibility(View.GONE);
            }
            @Override
            public void beforeTextChanged(CharSequence charSequence, int i, int i1, int i2) {}
            @Override
            public void onTextChanged(CharSequence charSequence, int i, int i1, int i2) {}
        });
        input_view.setOnItemClickListener((adapterView, _ignored, i, ignored1)->{
                String groupName = adapterView.getItemAtPosition(i).toString();
                String[] splited = groupName.split(" ");
                if (groupName.split(" ").length>1){
                    try {
                        String skobka = splited[splited.length-1];
                        int groupNum = Integer.parseInt(skobka.substring(skobka.length()-2,skobka.length()-1));
                        mainActivity.sp.edit().putString("current_group",splited[0]+"_"+groupNum).apply();
                        select_button.setVisibility(View.VISIBLE);
                    } catch (NumberFormatException ignored){}
                }
        });
    }

    private void updateInputAdapter(){
        mainActivity.setVisibleOfLoadingIndicator(true);
        if(input_view != null){
            new Thread(() -> {
                String[] array = mainActivity.scheduleUtils.getGroups();
                for(int i = 0; i < array.length; i++){
                    String[] splited = array[i].split("_");
                    if (splited.length>1){
                        try {
                            int groupNum = Integer.parseInt(splited[splited.length-1]);
                            splited[splited.length-1] = "";
                            String string = "";
                            for(String item : splited){
                                string += item;
                            }
                            array[i] = string + " (подгрупп. "+groupNum+")";
                        } catch (NumberFormatException ignored) {}
                    }
                }
                mainActivity.runOnUiThread(() -> {
                    input_view.setAdapter(new ArrayAdapter<String>(
                            mainActivity,
                            android.R.layout.simple_dropdown_item_1line,
                            array
                    ));
                    mainActivity.setVisibleOfLoadingIndicator(false);
                });
            }).start();
        }
    }
}