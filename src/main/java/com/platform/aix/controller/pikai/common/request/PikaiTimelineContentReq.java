package com.platform.aix.controller.pikai.common.request;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.util.Date;

/**
 * @author fuyanliang
 * @version V1.0.0
 * @date 2025年04月29日 18:37
 */
public class PikaiTimelineContentReq {
    private String content;
    private String tag;
    private String title;
    private String userId;
    private String contentUid;
    /** 可见范围：PRIVATE（仅自己） / PUBLIC（公开到看板，游客可见） */
    private String visibility;
    /** 记录日期，JSON 格式 yyyy-MM-dd；不传为当天 */
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "Asia/Shanghai")
    private Date contentDate;
    private String location;
    private String weather;
    private String mood;
    private Integer rating;

    public Date getContentDate() {
        return contentDate;
    }

    public void setContentDate(Date contentDate) {
        this.contentDate = contentDate;
    }

    public String getVisibility() {
        return visibility;
    }

    public void setVisibility(String visibility) {
        this.visibility = visibility;
    }

    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }
    public String getWeather() { return weather; }
    public void setWeather(String weather) { this.weather = weather; }
    public String getMood() { return mood; }
    public void setMood(String mood) { this.mood = mood; }
    public Integer getRating() { return rating; }
    public void setRating(Integer rating) { this.rating = rating; }

    public String getContentUid() {
        return contentUid;
    }

    public void setContentUid(String contentUid) {
        this.contentUid = contentUid;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public String getTag() {
        return tag;
    }

    public void setTag(String tag) {
        this.tag = tag;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }
}
