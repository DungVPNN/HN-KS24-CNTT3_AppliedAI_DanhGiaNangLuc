package vn.rikkei.jobmatch.ai;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Body của POST /api/ai/match.
 * cv bắt buộc, 50..6000 ký tự, không chỉ khoảng trắng; limit 1..5, mặc định 3.
 */
public record AiMatchRequest(
        @NotBlank(message = "cv là bắt buộc")
        @Size(min = 50, max = 6000, message = "cv phải từ 50 đến 6000 ký tự")
        String cv,

        @Min(value = 1, message = "limit phải từ 1 đến 5")
        @Max(value = 5, message = "limit phải từ 1 đến 5")
        Integer limit) {

    public static final int DEFAULT_LIMIT = 3;

    public int limitOrDefault() {
        return limit == null ? DEFAULT_LIMIT : limit;
    }
}
