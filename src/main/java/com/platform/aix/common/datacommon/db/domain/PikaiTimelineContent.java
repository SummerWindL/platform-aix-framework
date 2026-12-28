package com.platform.aix.common.datacommon.db.domain;

import com.platform.aix.common.datacommon.db.KeyMethodInterface;
import com.platform.aix.service.pikai.PikaiTimelineContentInterface;
import com.platform.core.base.BaseEntity;

import java.io.Serializable;
import java.util.Date;

public class PikaiTimelineContent extends BaseEntity implements Serializable, PikaiTimelineContentInterface, Cloneable, KeyMethodInterface<Integer> {
    private Integer id;

    private String title;

    private String content;

    private String tag;

    private String userId;

    private Object imgId;

    private Object videoId;

    private Date createTime;

    private Date updateTime;

    /**
     * 文章日期
     */
    private Date contentDate;

    public Date getContentDate() {
        return contentDate;
    }

    public void setContentDate(Date contentDate) {
        this.contentDate = contentDate;
    }

    // 新增字段写在下面
    private String contentUid;

    public String getContentUid() {
        return contentUid;
    }

    public void setContentUid(String contentUid) {
        this.contentUid = contentUid;
    }

    /** 可见范围：PRIVATE 仅自己可见；PUBLIC 公开到看板（含游客可见） */
    private String visibility;

    public String getVisibility() {
        return visibility;
    }

    public void setVisibility(String visibility) {
        this.visibility = visibility == null ? null : visibility.trim();
    }

    /** 软删除时间：null 表示正常，非 null 表示在回收站 */
    private Date deletedAt;

    public Date getDeletedAt() {
        return deletedAt;
    }

    public void setDeletedAt(Date deletedAt) {
        this.deletedAt = deletedAt;
    }

    /** 记录附加信息：地点 / 天气 / 心情 / 评分（1-5，0 表示未评分） */
    private String location;
    private String weather;
    private String mood;
    private Integer rating;

    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location == null ? null : location.trim(); }
    public String getWeather() { return weather; }
    public void setWeather(String weather) { this.weather = weather == null ? null : weather.trim(); }
    public String getMood() { return mood; }
    public void setMood(String mood) { this.mood = mood == null ? null : mood.trim(); }
    public Integer getRating() { return rating; }
    public void setRating(Integer rating) { this.rating = rating; }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title == null ? null : title.trim();
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content == null ? null : content.trim();
    }

    public String getTag() {
        return tag;
    }

    public void setTag(String tag) {
        this.tag = tag == null ? null : tag.trim();
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId == null ? null : userId.trim();
    }

    public Object getImgId() {
        return imgId;
    }

    public void setImgId(Object imgId) {
        this.imgId = imgId;
    }

    public Object getVideoId() {
        return videoId;
    }

    public void setVideoId(Object videoId) {
        this.videoId = videoId;
    }

    public Date getCreateTime() {
        return createTime;
    }

    public void setCreateTime(Date createTime) {
        this.createTime = createTime;
    }

    public Date getUpdateTime() {
        return updateTime;
    }

    public void setUpdateTime(Date updateTime) {
        this.updateTime = updateTime;
    }
}
