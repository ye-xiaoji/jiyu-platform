package com.jiyu.common.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jiyu.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

@AutoConfigureMockMvc
class GlobalExceptionHandlerTest extends AbstractIntegrationTest {
  @Autowired private MockMvc mockMvc;
  @Autowired private GlobalExceptionHandler exceptionHandler;

  @Test
  @WithMockUser
  void bizExceptionShouldReturnBusinessCodeWithHttp200() throws Exception {
    mockMvc
        .perform(get("/test/errors/biz"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
        .andExpect(jsonPath("$.message").value("测试业务错误"));
  }

  @Test
  @WithMockUser
  void validationExceptionShouldReturnHttp400() throws Exception {
    mockMvc
        .perform(
            post("/test/errors/validation")
                .contentType(APPLICATION_JSON)
                .content("{\"value\":\"\"}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
        .andExpect(jsonPath("$.message").value("值不能为空"));
  }

  @Test
  @WithMockUser
  void unexpectedExceptionShouldNotExposeInternalMessage() throws Exception {
    mockMvc
        .perform(get("/test/errors/unexpected"))
        .andExpect(status().isInternalServerError())
        .andExpect(jsonPath("$.code").value("INTERNAL_ERROR"))
        .andExpect(
            content()
                .string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("内部敏感信息"))));
  }

  @Test
  @WithMockUser
  void unsupportedHttpMethodShouldReturn405() throws Exception {
    mockMvc
        .perform(post("/test/errors/method"))
        .andExpect(status().isMethodNotAllowed())
        .andExpect(jsonPath("$.code").value("METHOD_NOT_ALLOWED"))
        .andExpect(jsonPath("$.message").value("请求方法不被允许"));
  }

  @Test
  @WithMockUser
  void nonexistentApiShouldReturn404() throws Exception {
    mockMvc
        .perform(get("/api/nonexistent"))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("NOT_FOUND"))
        .andExpect(jsonPath("$.message").value("接口不存在"));
  }

  @Test
  void multipartLimitShouldReturnMediaTooLargeBusinessCode() {
    var response =
        exceptionHandler.handleMaxUploadSizeExceeded(new MaxUploadSizeExceededException(5));
    assertThat(response.getStatusCode().value()).isEqualTo(200);
    assertThat(response.getBody().code()).isEqualTo("MEDIA_TOO_LARGE");
  }
}
