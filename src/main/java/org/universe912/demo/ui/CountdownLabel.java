package org.universe912.demo.ui;
// AI generated
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.scene.control.Label;
import javafx.util.Duration;

import java.time.Instant;

public class CountdownLabel extends Label {

    private final Timeline timeline;
    private Instant endTime;
    private long totalMillis;
    private long remainingMillis;
    private Runnable onFinished;

    public CountdownLabel() {
        timeline = new Timeline(new KeyFrame(Duration.millis(100), e -> tick()));
        timeline.setCycleCount(Timeline.INDEFINITE);
    }

    /** 开始倒计时，单位毫秒 */
    public void start(long millis, Runnable onFinished) {
        this.totalMillis = millis;
        this.remainingMillis = millis;
        this.onFinished = onFinished;
        this.endTime = Instant.now().plusMillis(millis);
        updateText(millis);
        timeline.playFromStart();
    }

    /** 暂停 */
    public void pause() {
        if (timeline.getStatus() == javafx.animation.Animation.Status.RUNNING) {
            remainingMillis = Math.max(0, endTime.toEpochMilli() - Instant.now().toEpochMilli());
            timeline.pause();
        }
    }

    /** 恢复 */
    public void resume() {
        if (timeline.getStatus() == javafx.animation.Animation.Status.PAUSED) {
            endTime = Instant.now().plusMillis(remainingMillis);
            timeline.play();
        }
    }

    /** 停止/重置 */
    public void stop() {
        timeline.stop();
        remainingMillis = 0;
        updateText(0);
    }

    private void tick() {
        long left = endTime.toEpochMilli() - Instant.now().toEpochMilli();
        if (left <= 0) {
            timeline.stop();
            updateText(0);
            if (onFinished != null) {
                onFinished.run();
            }
            return;
        }
        updateText(left);
    }

    private void updateText(long millis) {
        long totalSeconds = millis / 1000;
        long minutes = totalSeconds / 60;
        long seconds = totalSeconds % 60;
        setText(String.format("%02d:%02d", minutes, seconds));
    }
}