package com.jiyu.community.domain;

/**
 * 技术文章分类及其展示语义。
 */
public enum ArticleCategory {
    HARDWARE("硬件"),
    SOFTWARE("软件"),
    ALGORITHM("算法"),
    ROS_ROS2("ROS / ROS2"),
    CONTROL_MOTION("控制与运动"),
    COMPUTER_VISION("计算机视觉"),
    EMBEDDED("嵌入式"),
    MECHANICAL_STRUCTURE("机械结构"),
    PROJECT_SHOWCASE("项目展示");

    private final String text;

    ArticleCategory(String text) {
        this.text = text;
    }

    public String getText() {
        return text;
    }
}
