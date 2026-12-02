package com.courseman.api.apidocs;

import static org.assertj.core.api.Assertions.assertThat;

import com.courseman.api.support.AuthTestBase;
import org.junit.jupiter.api.Test;

/** Default configuration (what prod uses): the OpenAPI document and Swagger UI are not served. */
class ApiDocsDisabledByDefaultTest extends AuthTestBase {

    @Test
    void apiDocsAndSwaggerUi_notServed() throws Exception {
        for (String path : new String[] {"/v3/api-docs", "/v3/api-docs/swagger-config", "/swagger-ui/index.html", "/swagger-ui.html"}) {
            int status = mvc.perform(getReq(path)).andReturn().getResponse().getStatus();
            assertThat(status).as(path).isIn(401, 404);
        }
    }
}
