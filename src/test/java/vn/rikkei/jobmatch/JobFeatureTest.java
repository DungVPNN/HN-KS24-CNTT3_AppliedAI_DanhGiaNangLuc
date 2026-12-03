package vn.rikkei.jobmatch;

import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/** Test cho các lỗi Intern (4.1) và tính năng Fresher (4.2). */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class JobFeatureTest {

    @Autowired
    private MockMvc mvc;

    // ---------- 4.1 Intern ----------

    @Test
    void b1_locSkillTheoChuoiConKhongPhanBietHoaThuong() throws Exception {
        // "java" là chuỗi con của cả "Java" và "JavaScript" nên khớp tin 1 và 2.
        mvc.perform(get("/api/jobs").param("skill", "java"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(2)))
                .andExpect(jsonPath("$.content[0].id").value(1))
                .andExpect(jsonPath("$.content[1].id").value(2));

        mvc.perform(get("/api/jobs").param("skill", "SQL"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(2)))
                .andExpect(jsonPath("$.content[0].id").value(1))
                .andExpect(jsonPath("$.content[1].id").value(5));
    }

    @Test
    void b2_danhSachChiGomTinOpen() throws Exception {
        mvc.perform(get("/api/jobs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].status", everyItem(is("OPEN"))))
                .andExpect(jsonPath("$.content[?(@.id == 4)]", hasSize(0)));
    }

    @Test
    void b3_nopHoSoVaoTinDaDongTra409() throws Exception {
        mvc.perform(post("/api/jobs/4/applications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"candidateEmail\":\"moi.nguoi@example.com\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("JOB_CLOSED"));
    }

    // ---------- 4.2 Fresher ----------

    @Test
    void f1_chuyenTrangThaiDungVaHiredDongTin() throws Exception {
        mvc.perform(patch("/api/applications/1/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"REVIEWING\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REVIEWING"));

        mvc.perform(patch("/api/applications/1/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"HIRED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("HIRED"));

        mvc.perform(get("/api/jobs/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CLOSED"));
    }

    @Test
    void f2_loiChuyenTrangThaiDungMa() throws Exception {
        // SUBMITTED -> HIRED không hợp lệ
        mvc.perform(patch("/api/applications/1/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"HIRED\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("INVALID_TRANSITION"));

        // Giá trị trạng thái lạ -> 400 VALIDATION_FAILED
        mvc.perform(patch("/api/applications/1/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"DONE\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("VALIDATION_FAILED"));

        // Không có hồ sơ -> 404
        mvc.perform(patch("/api/applications/9999/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"REVIEWING\"}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("NOT_FOUND"));
    }

    @Test
    void f3_f4_hoSoCuaMotTinDungThuTuVaLocStatus() throws Exception {
        mvc.perform(get("/api/jobs/2/applications"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].id").value(2))
                .andExpect(jsonPath("$[1].id").value(3));

        mvc.perform(get("/api/jobs/2/applications").param("status", "SUBMITTED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(3));

        mvc.perform(get("/api/jobs/2/applications").param("status", "KHONG_CO"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("BAD_REQUEST"));

        mvc.perform(get("/api/jobs/9999/applications"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("NOT_FOUND"));

        mvc.perform(get("/api/jobs/5/applications"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void f5_thongKeTheoCapDo() throws Exception {
        mvc.perform(get("/api/jobs/stats"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.byLevel", hasSize(4)))
                .andExpect(jsonPath("$.byLevel[0].level").value("INTERN"))
                .andExpect(jsonPath("$.byLevel[0].openJobs").value(1))
                .andExpect(jsonPath("$.byLevel[0].applications").value(1))
                .andExpect(jsonPath("$.byLevel[1].level").value("FRESHER"))
                .andExpect(jsonPath("$.byLevel[1].openJobs").value(2))
                .andExpect(jsonPath("$.byLevel[1].applications").value(2))
                .andExpect(jsonPath("$.byLevel[2].level").value("JUNIOR"))
                .andExpect(jsonPath("$.byLevel[2].openJobs").value(1))
                .andExpect(jsonPath("$.byLevel[2].applications").value(0))
                .andExpect(jsonPath("$.byLevel[3].level").value("MIDDLE"))
                .andExpect(jsonPath("$.byLevel[3].openJobs").value(0))
                .andExpect(jsonPath("$.byLevel[3].applications").value(0));
    }
}
