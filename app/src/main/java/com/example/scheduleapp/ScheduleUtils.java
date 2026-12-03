package com.example.scheduleapp;

import android.content.Context;
import android.content.SharedPreferences;
import android.net.ConnectivityManager;
import android.net.NetworkCapabilities;
import android.util.Log;

import org.apache.poi.ss.usermodel.CellType;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import com.example.scheduleapp.Classes.*;

import java.io.IOException;
import java.io.OutputStream;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;
import java.nio.charset.StandardCharsets;
import java.time.MonthDay;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Locale;
import java.util.Objects;

public class ScheduleUtils {

    MainActivity mainActivity;
    final static String groupsUrl = "https://timetable.magtu.ru/api/v2/groups";
//    final static String findUrl_ = "https://timetable.magtu.ru/api/v2/search?q=";
    final static String scheduleUrl = "https://timetable.magtu.ru/";

    ///
    /// [
    ///     {
    ///         "weekIsEven":"", // чётность недели
    ///         "days":[ // дни
    ///                 {
    ///                     "weekDay":"Понедельник", //
    ///                     "date":"12.12", // дата
    ///                     "lessons":[ // пары/уроки
    ///                             {
    ///                                 "id":"0", // по счёту, отображается в визуале
    ///                                 "subject":"География", // предмет, отображается в визуале
    ///                                 "type":"Лекция", // лекция/практика/т.п., отображается в визуале
    ///                                 "time":"10:10 — 11:40", // время, больше и сказать нечего
    ///                                 "teacher":"Маликова К.К.", // преподователь
    ///                                 "auditory":"У804", // аудитория
    ///                             }
    ///                         ],
    ///                 }
    ///             ]
    ///     }
    /// ]
    private JSONArray getSchedule(String groupName) {
        JSONArray JAWeeks = new JSONArray();
        try {
            String html = get(scheduleUrl+groupName);
            Document doc = Jsoup.parse(html);

            Elements elsWeeks = doc.select("div.week");

            for (Element elWeek : elsWeeks){
                JSONObject JOWeek = new JSONObject();
                JOWeek.put("weekIsEven",
                        elWeek.select("div.week-name").text().equals("Четная"));
                JSONArray JADays = new JSONArray();
                Elements elsDays = elWeek.select("div.day");
                for (Element elDay : elsDays){
                    JSONObject JODay = new JSONObject();
                    String[] splitedNameDate = String.join("", elDay.select("div.day-name").eachText()).split(" ");
                    JODay.put("weekDay", splitedNameDate[0]);
                    String formatedDate = formatDate(splitedNameDate[1]+" "+splitedNameDate[2]);
                    JODay.put("date", formatedDate);
                    JSONArray JALessons = new JSONArray();
                    Elements elsLessons = elDay.select("[id*=\"less-\"]");
                    for (Element elLesson : elsLessons){
                        JSONObject JOLesson = new JSONObject();
                        JOLesson.put("subject", elLesson.select("div.title").text());
                        JOLesson.put("type", elLesson.select("div.ad.clearfix").textNodes().get(0));
                        JOLesson.put("teacher", elLesson.select("div.teacher").text());
                        JOLesson.put("auditory", elLesson.select("div.aud").text());
                        JOLesson.put("time", elLesson.select("div.time").text());
                        JOLesson.put("id", elLesson.select("div.couple-number").text());
                        JALessons.put(JOLesson);
                    }
                    JODay.put("lessons",JALessons);
                    JADays.put(JODay);
                }
                JOWeek.put("days", JADays);
                JAWeeks.put(JOWeek);
            }
        } catch (Exception e){
            Log.e("LOG", e.toString());
        }
        return JAWeeks;
    }


    /// Выводит список групп (в массиве для адаптера)
    public String[] getGroups() {
        try {
            String response = get(groupsUrl);
            if (response == null || response.equals("timeout") || response.equals("no-network")) {
                return new String[]{};
            }
            JSONArray JAGroups = new JSONArray(response);
            String[] returnArray = new String[JAGroups.length()];
            JSONObject groupsCounter = new JSONObject();
            for (int i = 0; i<JAGroups.length(); i++){
                String currentName = JAGroups.getJSONObject(i).getString("name");
                if(groupsCounter.has(currentName)){
                    groupsCounter.put(currentName, groupsCounter.getInt(currentName)+1);
                }else{
                    groupsCounter.put(currentName, 1);
                }
                returnArray[i] = currentName+"_"+groupsCounter.getInt(currentName);
            }
            return returnArray;
        } catch (Exception ignored) {}
        return new String[]{};
    }

    public List<Day> getScheduleInClasses(SharedPreferences sp){
        String currentGroup = sp.getString("current_group","");
        if(currentGroup.isEmpty()) return null;
        List<Day> returnDays = new ArrayList<>();
        try{
            JSONArray JASchedule = getSchedule(currentGroup);
            if (JASchedule.length()==0){
                JASchedule = new JSONArray(sp.getString(currentGroup+"_schedule", String.valueOf(new JSONArray())));
            } else {
                sp.edit().putString(currentGroup+"_schedule", JASchedule.toString()).apply();
            }
            for(int weekI = 0; weekI<JASchedule.length(); weekI++){
                JSONObject JOWeek = JASchedule.getJSONObject(weekI);
                String weekIsEven = JOWeek.getBoolean("weekIsEven") ? "Чётная" : "Нечётная";
                JSONArray JADays = JOWeek.getJSONArray("days");
                for (int dayI = 0; dayI<JADays.length(); dayI++){
                    JSONObject JODay = JADays.getJSONObject(dayI);
                    String weekDay = JODay.getString("weekDay");
                    String date = JODay.getString("date");
                    JSONArray JALessons = JODay.getJSONArray("lessons");
                    List<Lesson> lessons = new ArrayList<>();
                    for (int lessonI = 0; lessonI<JALessons.length(); lessonI++){
                        JSONObject JOLesson = JALessons.getJSONObject(lessonI);
                        int id = JOLesson.getInt("id");
                        String subject = JOLesson.getString("subject");
                        String time = JOLesson.getString("time");
                        String teacher = JOLesson.getString("teacher");
                        String auditory = JOLesson.getString("auditory");
                        String type = JOLesson.getString("type");
                        lessons.add(new Lesson(id,1,subject,time,teacher,auditory,type));
                    }
                    Day day = new Day(weekDay,date,weekIsEven,lessons);
                    returnDays.add(day);
                }
            }
        } catch (Exception e){
            Log.e("LOG", e.toString());
        }
        return returnDays;
    }

    private String formatDate(String date){
        DateTimeFormatter inputForm = DateTimeFormatter.ofPattern("d MMMM", new Locale("ru"));
        DateTimeFormatter outForm = DateTimeFormatter.ofPattern("dd.MM");
        return MonthDay.parse(date,inputForm).format(outForm);
    }

    /// Проверка на подключение к интернету
    private boolean isHaveNetwork(){
        if (mainActivity == null){
            return false;
        }
        ConnectivityManager connManager =
                (ConnectivityManager) mainActivity.getApplicationContext().getSystemService(Context.CONNECTIVITY_SERVICE);
        NetworkCapabilities capabilities =
                connManager.getNetworkCapabilities(connManager.getActiveNetwork());
        if (capabilities != null && (capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                        capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ||
                        capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET))){
            return true;
        }
        return false;
    }

    private String get(String url){
        if(!isHaveNetwork()){
            Log.e("LOG","HTML connection error: no network");
            return "no-network";
        }
        String html = "";
        try {
            HttpURLConnection connection = (HttpURLConnection) new URL(url).openConnection();
            connection.setRequestProperty("User-Agent", "Mozilla/5.0");
            connection.setReadTimeout(5000);
            connection.setConnectTimeout(5000);
            try (BufferedReader br = new BufferedReader(
                    new InputStreamReader(connection.getInputStream(), "UTF-8"))) {
                StringBuilder sb = new StringBuilder();
                String ln;
                while ((ln = br.readLine()) != null) sb.append(ln);
                html = sb.toString();
            } catch (Exception e) {
                Log.e("LOG", "HTML bufferedReader error:\n" + e);
            } finally {
                connection.disconnect();
            }
        } catch (SocketTimeoutException | UnknownHostException timeoutException) {
            Log.e("LOG","HTML connection error: timeout catch");
            return "timeout";
        } catch (Exception e) {
            Log.e("LOG","HTML connection error:\n"+e);
        }
        return html;
    }
    private String post(String url, String body){
        if(!isHaveNetwork()){
            Log.e("LOG","HTML connection error: no network");
            return "no-network";
        }
        try {
            HttpURLConnection connection = (HttpURLConnection) new URL(url).openConnection();
            connection.setRequestMethod("POST");
            connection.setDoInput(true);
            connection.setDoOutput(true);
            connection.setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8");
            connection.setRequestProperty("Accept", "application/json");
            connection.setRequestProperty("User-Agent", "Mozilla/5.0");
            connection.setConnectTimeout(5000);
            connection.setReadTimeout(5000);
            try (OutputStream outputStream = connection.getOutputStream()) {
                byte[] output = body.getBytes("UTF-8");
                outputStream.write(output);
            }
            int responseCode = connection.getResponseCode();
            InputStream inputStream;
            if (responseCode >= 200 && responseCode < 300) {
                inputStream = connection.getInputStream();
            } else {
                inputStream = connection.getErrorStream();
            }
            StringBuilder stringBuilder = new StringBuilder();
            try (BufferedReader bufferedReader = new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {
                String line;
                while ((line = bufferedReader.readLine()) != null){
                    stringBuilder.append(line);
                }
            }
            return stringBuilder.toString();
        } catch (SocketTimeoutException | UnknownHostException timeoutException) {
            Log.e("LOG","HTML connection error: timeout catch");
            return "timeout";
        } catch (Exception e) {
            Log.e("LOG","HTML connection error:\n"+e);
            return null;
        }
    }
}
