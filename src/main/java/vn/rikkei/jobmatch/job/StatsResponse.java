package vn.rikkei.jobmatch.job;

import java.util.List;

/** Thống kê theo cấp độ: luôn đủ 4 cấp độ theo thứ tự INTERN, FRESHER, JUNIOR, MIDDLE. */
public record StatsResponse(List<LevelStat> byLevel) {

    public record LevelStat(String level, long openJobs, long applications) {
    }
}
