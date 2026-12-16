package org.tkit.onecx.themes.bff.rs;

import static io.restassured.RestAssured.given;
import static jakarta.ws.rs.core.MediaType.APPLICATION_JSON;
import static jakarta.ws.rs.core.Response.Status.NO_CONTENT;
import static jakarta.ws.rs.core.Response.Status.OK;
import static org.mockserver.model.HttpRequest.request;
import static org.mockserver.model.HttpResponse.response;

import java.io.File;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import jakarta.ws.rs.HttpMethod;
import jakarta.ws.rs.core.Response;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockserver.client.MockServerClient;
import org.mockserver.model.JsonBody;
import org.mockserver.model.MediaType;
import org.tkit.onecx.themes.bff.rs.controllers.IconRestController;

import gen.org.tkit.onecx.theme.bff.clients.model.*;
import gen.org.tkit.onecx.theme.bff.rs.internal.model.*;
import io.quarkiverse.mockserver.test.InjectMockServerClient;
import io.quarkus.test.common.http.TestHTTPEndpoint;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.keycloak.client.KeycloakTestClient;

@QuarkusTest
@TestHTTPEndpoint(IconRestController.class)
class IconRestControllerTest extends AbstractTest {

    KeycloakTestClient keycloakClient = new KeycloakTestClient();

    private static final File FILE = new File(
            Objects.requireNonNull(ImageRestControllerTest.class.getResource("/iconsets/mdi-test-iconset.json")).getFile());

    @InjectMockServerClient
    MockServerClient mockServerClient;

    static final String MOCK_ID = "MOCK_ICON";

    @BeforeEach
    void resetExpectation() {
        try {
            mockServerClient.clear(MOCK_ID);
        } catch (Exception _) {
            //  mockId not existing
        }
    }

    @Test
    void findIconsByNamesAndRefId_Test() {

        IconListResponse iconListResponse = new IconListResponse();
        Icon icon1 = new Icon();
        icon1.setName("prime:abc");
        icon1.setBody("someBody");
        icon1.setType("SVG");

        Icon icon2 = new Icon();
        icon2.setName("prime:def");
        icon2.setBody("someBody");
        icon2.setType("SVG");

        iconListResponse.setIcons(List.of(icon1, icon2));
        IconCriteria criteria = new IconCriteria();
        criteria.setNames(List.of("prime:abc", "prime:def"));

        mockServerClient.when(request().withPath("/internal/icons/theme1").withMethod(HttpMethod.POST)
                .withBody(JsonBody.json(criteria)))
                .withId("mock")
                .respond(httpRequest -> response().withStatusCode(Response.Status.OK.getStatusCode())
                        .withContentType(MediaType.APPLICATION_JSON)
                        .withBody(JsonBody.json(iconListResponse)));

        IconCriteriaDTO criteriaDTO = new IconCriteriaDTO();
        criteriaDTO.setNames(List.of("prime:abc", "prime:def"));
        var output = given()
                .when()
                .auth().oauth2(keycloakClient.getAccessToken(ADMIN))
                .header(APM_HEADER_PARAM, ADMIN)
                .contentType(APPLICATION_JSON)
                .body(criteriaDTO)
                .pathParam("refId", "theme1")
                .post("/icons/{refId}")
                .then()
                .statusCode(Response.Status.OK.getStatusCode())
                .contentType(APPLICATION_JSON)
                .extract().as(IconListResponseDTO.class);

        Assertions.assertEquals(iconListResponse.getIcons().size(), output.getIcons().size());
        mockServerClient.clear("mock");
    }

    @Test
    void findIconsByNamesAndRefId_Missing_Criteria_Test() {

        given()
                .when()
                .auth().oauth2(keycloakClient.getAccessToken(ADMIN))
                .header(APM_HEADER_PARAM, ADMIN)
                .contentType(APPLICATION_JSON)
                .pathParam("refId", "theme1")
                .post("/icons/{refId}")
                .then()
                .statusCode(Response.Status.BAD_REQUEST.getStatusCode());
    }

    @Test
    void findIconsByNamesAndRefId_Client_Eception_Test() {
        IconCriteria criteria = new IconCriteria();
        criteria.setNames(List.of("prime:abc", "prime:def"));

        mockServerClient.when(request().withPath("/internal/icons/theme1").withMethod(HttpMethod.POST)
                .withBody(JsonBody.json(criteria)))
                .withId("mock")
                .respond(httpRequest -> response().withStatusCode(Response.Status.BAD_REQUEST.getStatusCode()));
        IconCriteriaDTO criteriaDTO = new IconCriteriaDTO();
        criteriaDTO.setNames(List.of("prime:abc", "prime:def"));
        given()
                .when()
                .auth().oauth2(keycloakClient.getAccessToken(ADMIN))
                .header(APM_HEADER_PARAM, ADMIN)
                .contentType(APPLICATION_JSON)
                .body(criteriaDTO)
                .pathParam("refId", "theme1")
                .post("/icons/{refId}")
                .then()
                .statusCode(Response.Status.BAD_REQUEST.getStatusCode());

        mockServerClient.clear("mock");
    }

    @Test
    void uploadIconSet() {

        var refId = "themeName";

        mockServerClient
                .when(request().withPath("/internal/iconsets/themeName/upload")
                        .withMethod(HttpMethod.POST))
                .withPriority(100)
                .withId(MOCK_ID)
                .respond(httpRequest -> response().withStatusCode(OK.getStatusCode()));

        given()
                .when()
                .auth().oauth2(keycloakClient.getAccessToken(ADMIN))
                .header(APM_HEADER_PARAM, ADMIN)
                .pathParam("refId", refId)
                .when()
                .body(FILE)
                .contentType(APPLICATION_JSON)
                .post("/iconsets/{refId}")
                .then()
                .statusCode(OK.getStatusCode());
    }

    @Test
    void uploadIconSetAlreadyExists_Test() {
        // payload and content type as sent by the svc
        var problemDetailJson = "{\"errorCode\":\"ICONSET_ALREADY_EXISTS\",\"detail\":\"Iconset with prefix 'mdi' already exists\","
                + "\"params\":[{\"key\":\"constraint\",\"value\":\"x\"}],\"invalidParams\":[]}";

        mockServerClient
                .when(request().withPath("/internal/iconsets/themeName/upload")
                        .withMethod(HttpMethod.POST))
                .withPriority(100)
                .withId(MOCK_ID)
                .respond(httpRequest -> response().withStatusCode(Response.Status.BAD_REQUEST.getStatusCode())
                        .withContentType(MediaType.parse("application/json;charset=UTF-8"))
                        .withBody(problemDetailJson));

        var output = given()
                .when()
                .auth().oauth2(keycloakClient.getAccessToken(ADMIN))
                .header(APM_HEADER_PARAM, ADMIN)
                .pathParam("refId", "themeName")
                .body(FILE)
                .contentType(APPLICATION_JSON)
                .post("/iconsets/{refId}")
                .then()
                .statusCode(Response.Status.BAD_REQUEST.getStatusCode())
                .contentType(APPLICATION_JSON)
                .extract().as(ProblemDetailResponseDTO.class);

        Assertions.assertEquals("ICONSET_ALREADY_EXISTS", output.getErrorCode());
    }

    @Test
    void importIconSetByUrl_Test() {

        var refId = "themeName";
        var url = "https://example.com/mdi-iconset.json";

        var iconSet = new IconSet();
        iconSet.setRefId(refId);
        iconSet.setPrefix("mdi");
        iconSet.setSourceUrl(url);
        var importDate = OffsetDateTime.parse("2026-12-11T10:00:00Z");
        iconSet.setImportDate(importDate);
        iconSet.setInfo(Map.of("name", "Material Design Icons", "total", 3));

        var importRequest = new ImportIconSetRequest().url(url);
        mockServerClient
                .when(request().withPath("/internal/iconsets/themeName/import-url")
                        .withMethod(HttpMethod.POST)
                        .withBody(JsonBody.json(importRequest)))
                .withPriority(100)
                .withId(MOCK_ID)
                .respond(httpRequest -> response().withStatusCode(OK.getStatusCode())
                        .withContentType(MediaType.APPLICATION_JSON)
                        .withBody(JsonBody.json(iconSet)));

        var output = given()
                .when()
                .auth().oauth2(keycloakClient.getAccessToken(ADMIN))
                .header(APM_HEADER_PARAM, ADMIN)
                .pathParam("refId", refId)
                .contentType(APPLICATION_JSON)
                .body(Map.of("url", url))
                .post("/iconsets/{refId}/import-url")
                .then()
                .statusCode(OK.getStatusCode())
                .contentType(APPLICATION_JSON)
                .extract().as(IconSetDTO.class);

        Assertions.assertEquals(refId, output.getRefId());
        Assertions.assertEquals("mdi", output.getPrefix());
        Assertions.assertEquals(url, output.getSourceUrl());
        Assertions.assertEquals(importDate, output.getImportDate());
        Assertions.assertEquals("Material Design Icons", ((Map<String, ?>) output.getInfo()).get("name"));
    }

    @Test
    void importIconSetByUrl_BadRequest_Test() {

        mockServerClient
                .when(request().withPath("/internal/iconsets/themeName/import-url")
                        .withMethod(HttpMethod.POST))
                .withPriority(100)
                .withId(MOCK_ID)
                .respond(httpRequest -> response()
                        .withStatusCode(Response.Status.BAD_REQUEST.getStatusCode())
                        .withContentType(MediaType.parse("application/json;charset=UTF-8"))
                        .withBody("{\"errorCode\":\"SOURCE_URL_ALREADY_SET\"}"));

        var output = given()
                .when()
                .auth().oauth2(keycloakClient.getAccessToken(ADMIN))
                .header(APM_HEADER_PARAM, ADMIN)
                .pathParam("refId", "themeName")
                .contentType(APPLICATION_JSON)
                .body(Map.of("url", "https://example.com/mdi-iconset.json"))
                .post("/iconsets/{refId}/import-url")
                .then()
                .statusCode(Response.Status.BAD_REQUEST.getStatusCode())
                .contentType(APPLICATION_JSON)
                .extract().as(ProblemDetailResponseDTO.class);

        Assertions.assertEquals("SOURCE_URL_ALREADY_SET", output.getErrorCode());
    }

    @Test
    void getIconSetsByRefId_Test() {

        var refId = "themeName";

        GetIconSetsResponse response = new GetIconSetsResponse();
        IconSet iconSet = new IconSet();
        iconSet.setPrefix("mdi");
        response.setIconSets(List.of(iconSet));

        mockServerClient
                .when(request().withPath("/internal/iconsets/themeName").withMethod(HttpMethod.GET))
                .withPriority(100)
                .withId(MOCK_ID)
                .respond(httpRequest -> response().withStatusCode(OK.getStatusCode())
                        .withContentType(MediaType.APPLICATION_JSON)
                        .withBody(JsonBody.json(response)));

        var output = given()
                .when()
                .auth().oauth2(keycloakClient.getAccessToken(ADMIN))
                .header(APM_HEADER_PARAM, ADMIN)
                .contentType(APPLICATION_JSON)
                .pathParam("refId", refId)
                .get("/iconsets/{refId}")
                .then()
                .statusCode(OK.getStatusCode())
                .contentType(APPLICATION_JSON)
                .extract().as(GetIconSetsResponseDTO.class);

        Assertions.assertEquals(response.getIconSets().size(), output.getIconSets().size());
    }

    @Test
    void deleteIconSet_Test() {

        var refId = "themeName";

        mockServerClient
                .when(request().withPath("/internal/iconsets/themeName/mdi")
                        .withMethod(HttpMethod.DELETE))
                .withPriority(100)
                .withId(MOCK_ID)
                .respond(httpRequest -> response().withStatusCode(NO_CONTENT.getStatusCode()));

        given()
                .when()
                .auth().oauth2(keycloakClient.getAccessToken(ADMIN))
                .header(APM_HEADER_PARAM, ADMIN)
                .pathParam("refId", refId)
                .pathParam("prefix", "mdi")
                .when()
                .contentType(APPLICATION_JSON)
                .delete("/iconsets/{refId}/{prefix}")
                .then()
                .statusCode(NO_CONTENT.getStatusCode());
    }

    @Test
    void deleteIconSet_containsLockedIcons_Test() {

        var iconSet = new IconSet();
        iconSet.setRefId("themeName");
        iconSet.setPrefix("mdi");
        iconSet.setIconCount(1);
        var deleteResponse = new DeleteIconSetResponse();
        deleteResponse.setDeleted(false);
        deleteResponse.setErrorCode("ICONSET_CONTAINS_LOCKED_ICONS");
        deleteResponse.setResource(iconSet);

        mockServerClient
                .when(request().withPath("/internal/iconsets/themeName/mdi")
                        .withMethod(HttpMethod.DELETE))
                .withPriority(100)
                .withId(MOCK_ID)
                .respond(httpRequest -> response().withStatusCode(OK.getStatusCode())
                        .withContentType(MediaType.APPLICATION_JSON)
                        .withBody(JsonBody.json(deleteResponse)));

        var output = given()
                .when()
                .auth().oauth2(keycloakClient.getAccessToken(ADMIN))
                .header(APM_HEADER_PARAM, ADMIN)
                .pathParam("refId", "themeName")
                .pathParam("prefix", "mdi")
                .contentType(APPLICATION_JSON)
                .delete("/iconsets/{refId}/{prefix}")
                .then()
                .statusCode(OK.getStatusCode())
                .contentType(APPLICATION_JSON)
                .extract().as(DeleteIconSetResponseDTO.class);

        Assertions.assertEquals(Boolean.FALSE, output.getDeleted());
        Assertions.assertEquals("ICONSET_CONTAINS_LOCKED_ICONS", output.getErrorCode());
        Assertions.assertEquals("mdi", output.getResource().getPrefix());
        Assertions.assertEquals(1, output.getResource().getIconCount());
    }

    @Test
    void updateIcon_allFields_Test() {

        var updateIcon = new UpdateIcon();
        updateIcon.setModificationCount(3);
        updateIcon.setName("mdi:new");
        updateIcon.setType("SVG");
        updateIcon.setPrefix("mdi");
        updateIcon.setVersion("1.2.3");
        updateIcon.setLocked(true);
        updateIcon.setParent("mdi:home");

        // the mock only matches if all fields are forwarded
        mockServerClient
                .when(request().withPath("/internal/icons/themeName/icon-1")
                        .withMethod(HttpMethod.PUT)
                        .withBody(JsonBody.json(updateIcon)))
                .withPriority(100)
                .withId(MOCK_ID)
                .respond(httpRequest -> response().withStatusCode(NO_CONTENT.getStatusCode()));

        var updateIconDTO = new UpdateIconDTO();
        updateIconDTO.setModificationCount(3);
        updateIconDTO.setName("mdi:new");
        updateIconDTO.setType("SVG");
        updateIconDTO.setPrefix("mdi");
        updateIconDTO.setVersion("1.2.3");
        updateIconDTO.setLocked(true);
        updateIconDTO.setParent("mdi:home");

        given()
                .when()
                .auth().oauth2(keycloakClient.getAccessToken(ADMIN))
                .header(APM_HEADER_PARAM, ADMIN)
                .pathParam("refId", "themeName")
                .pathParam("id", "icon-1")
                .contentType(APPLICATION_JSON)
                .body(updateIconDTO)
                .put("/icons/{refId}/{id}")
                .then()
                .statusCode(NO_CONTENT.getStatusCode());
    }

    @Test
    void updateIcon_optimisticLock_Test() {

        var problemDetail = new ProblemDetailResponse();
        problemDetail.setErrorCode("OPTIMISTIC_LOCK");
        mockServerClient
                .when(request().withPath("/internal/icons/themeName/icon-1").withMethod(HttpMethod.PUT))
                .withPriority(100)
                .withId(MOCK_ID)
                .respond(httpRequest -> response().withStatusCode(Response.Status.BAD_REQUEST.getStatusCode())
                        .withContentType(MediaType.APPLICATION_JSON)
                        .withBody(JsonBody.json(problemDetail)));

        var output = given()
                .when()
                .auth().oauth2(keycloakClient.getAccessToken(ADMIN))
                .header(APM_HEADER_PARAM, ADMIN)
                .pathParam("refId", "themeName")
                .pathParam("id", "icon-1")
                .contentType(APPLICATION_JSON)
                .body(new UpdateIconDTO())
                .put("/icons/{refId}/{id}")
                .then()
                .statusCode(Response.Status.BAD_REQUEST.getStatusCode())
                .contentType(APPLICATION_JSON)
                .extract().as(ProblemDetailResponseDTO.class);

        Assertions.assertEquals("OPTIMISTIC_LOCK", output.getErrorCode());
    }

    @Test
    void findIconsByCriteria_locked_Test() {

        var icon = new Icon();
        icon.setId("icon-1");
        icon.setName("mdi:abc");
        icon.setPrefix("mdi");
        icon.setVersion("1.0");
        icon.setLocked(true);
        var iconListResponse = new IconListResponse();
        iconListResponse.setIcons(List.of(icon));
        var criteria = new IconCriteria();
        criteria.setPrefix("mdi");
        criteria.setLocked(true);

        // the mock only matches if prefix and locked are forwarded
        mockServerClient.when(request().withPath("/internal/icons/theme1").withMethod(HttpMethod.POST)
                .withBody(JsonBody.json(criteria)))
                .withId(MOCK_ID)
                .respond(httpRequest -> response().withStatusCode(Response.Status.OK.getStatusCode())
                        .withContentType(MediaType.APPLICATION_JSON)
                        .withBody(JsonBody.json(iconListResponse)));

        var criteriaDTO = new IconCriteriaDTO();
        criteriaDTO.setPrefix("mdi");
        criteriaDTO.setLocked(true);
        var output = given()
                .when()
                .auth().oauth2(keycloakClient.getAccessToken(ADMIN))
                .header(APM_HEADER_PARAM, ADMIN)
                .contentType(APPLICATION_JSON)
                .body(criteriaDTO)
                .pathParam("refId", "theme1")
                .post("/icons/{refId}")
                .then()
                .statusCode(Response.Status.OK.getStatusCode())
                .contentType(APPLICATION_JSON)
                .extract().as(IconListResponseDTO.class);

        Assertions.assertEquals(1, output.getIcons().size());
        var result = output.getIcons().get(0);
        Assertions.assertEquals("icon-1", result.getId());
        Assertions.assertEquals("mdi", result.getPrefix());
        Assertions.assertEquals("1.0", result.getVersion());
        Assertions.assertEquals(Boolean.TRUE, result.getLocked());
    }

    @Test
    void updateIcon_Test() {

        var updateIcon = new UpdateIcon();
        updateIcon.setName("mdi:new");
        updateIcon.setPrefix("other");
        updateIcon.setLocked(true);

        // the mock only matches if the fields are forwarded
        mockServerClient
                .when(request().withPath("/internal/icons/themeName/icon-1")
                        .withMethod(HttpMethod.PUT)
                        .withBody(JsonBody.json(updateIcon)))
                .withPriority(100)
                .withId(MOCK_ID)
                .respond(httpRequest -> response().withStatusCode(NO_CONTENT.getStatusCode()));

        var updateIconDTO = new UpdateIconDTO();
        updateIconDTO.setName("mdi:new");
        updateIconDTO.setPrefix("other");
        updateIconDTO.setLocked(true);

        given()
                .when()
                .auth().oauth2(keycloakClient.getAccessToken(ADMIN))
                .header(APM_HEADER_PARAM, ADMIN)
                .pathParam("refId", "themeName")
                .pathParam("id", "icon-1")
                .contentType(APPLICATION_JSON)
                .body(updateIconDTO)
                .put("/icons/{refId}/{id}")
                .then()
                .statusCode(NO_CONTENT.getStatusCode());
    }

    @Test
    void updateIcon_notFound_Test() {

        mockServerClient
                .when(request().withPath("/internal/icons/themeName/unknown").withMethod(HttpMethod.PUT))
                .withPriority(100)
                .withId(MOCK_ID)
                .respond(httpRequest -> response().withStatusCode(Response.Status.NOT_FOUND.getStatusCode()));

        given()
                .when()
                .auth().oauth2(keycloakClient.getAccessToken(ADMIN))
                .header(APM_HEADER_PARAM, ADMIN)
                .pathParam("refId", "themeName")
                .pathParam("id", "unknown")
                .contentType(APPLICATION_JSON)
                .body(new UpdateIconDTO())
                .put("/icons/{refId}/{id}")
                .then()
                .statusCode(Response.Status.NOT_FOUND.getStatusCode());
    }

    @Test
    void deleteIcon_Test() {

        mockServerClient
                .when(request().withPath("/internal/icons/themeName/icon-1").withMethod(HttpMethod.DELETE))
                .withPriority(100)
                .withId(MOCK_ID)
                .respond(httpRequest -> response().withStatusCode(NO_CONTENT.getStatusCode()));

        given()
                .when()
                .auth().oauth2(keycloakClient.getAccessToken(ADMIN))
                .header(APM_HEADER_PARAM, ADMIN)
                .pathParam("refId", "themeName")
                .pathParam("id", "icon-1")
                .delete("/icons/{refId}/{id}")
                .then()
                .statusCode(NO_CONTENT.getStatusCode());
    }

    @Test
    void deleteIcon_notFound_Test() {

        mockServerClient
                .when(request().withPath("/internal/icons/themeName/unknown").withMethod(HttpMethod.DELETE))
                .withPriority(100)
                .withId(MOCK_ID)
                .respond(httpRequest -> response().withStatusCode(Response.Status.NOT_FOUND.getStatusCode()));

        given()
                .when()
                .auth().oauth2(keycloakClient.getAccessToken(ADMIN))
                .header(APM_HEADER_PARAM, ADMIN)
                .pathParam("refId", "themeName")
                .pathParam("id", "unknown")
                .delete("/icons/{refId}/{id}")
                .then()
                .statusCode(Response.Status.NOT_FOUND.getStatusCode());
    }

    @Test
    void updateIcon_Without_Write_Permission_Get_Forbidden_Test() {
        // standard USER (bob) has only read access to icons, so a write is FORBIDDEN
        given()
                .when()
                .auth().oauth2(keycloakClient.getAccessToken(USER))
                .header(APM_HEADER_PARAM, USER)
                .contentType(APPLICATION_JSON)
                .body(new UpdateIconDTO())
                .pathParam("refId", "themeName")
                .pathParam("id", "icon-1")
                .put("/icons/{refId}/{id}")
                .then()
                .statusCode(Response.Status.FORBIDDEN.getStatusCode());
    }

    @Test
    void uploadIconSet_Without_Write_Permission_Get_Forbidden_Test() {
        // standard USER (bob) has only read access to icons, so an upload is FORBIDDEN
        given()
                .when()
                .auth().oauth2(keycloakClient.getAccessToken(USER))
                .header(APM_HEADER_PARAM, USER)
                .pathParam("refId", "themeName")
                .body(FILE)
                .contentType(APPLICATION_JSON)
                .post("/iconsets/{refId}")
                .then()
                .statusCode(Response.Status.FORBIDDEN.getStatusCode());
    }

    @Test
    void importIconSetByUrl_Without_Write_Permission_Get_Forbidden_Test() {
        // standard USER (bob) has only read access to icons, so an import is FORBIDDEN
        given()
                .when()
                .auth().oauth2(keycloakClient.getAccessToken(USER))
                .header(APM_HEADER_PARAM, USER)
                .pathParam("refId", "themeName")
                .body(Map.of("url", "https://example.com/mdi-iconset.json"))
                .contentType(APPLICATION_JSON)
                .post("/iconsets/{refId}/import-url")
                .then()
                .statusCode(Response.Status.FORBIDDEN.getStatusCode());
    }

    @Test
    void getIconSetsByRefId_Without_Read_Permission_Get_Forbidden_Test() {
        // user without any icons permission (mock "carol") is FORBIDDEN
        given()
                .when()
                .auth().oauth2(keycloakClient.getAccessToken(USER))
                .header(APM_HEADER_PARAM, "carol")
                .pathParam("refId", "themeName")
                .get("/iconsets/{refId}")
                .then()
                .statusCode(Response.Status.FORBIDDEN.getStatusCode());
    }

    @Test
    void findIconsByNamesAndRefId_Without_Read_Permission_Get_Forbidden_Test() {
        given()
                .when()
                .auth().oauth2(keycloakClient.getAccessToken(USER))
                .header(APM_HEADER_PARAM, "carol")
                .contentType(APPLICATION_JSON)
                .body(new IconCriteriaDTO())
                .pathParam("refId", "theme1")
                .post("/icons/{refId}")
                .then()
                .statusCode(Response.Status.FORBIDDEN.getStatusCode());
    }

    @Test
    void findIconsByNamesAndRefId_With_Read_Permission_Test() {
        // standard USER (bob) has read access to icons, so a read succeeds
        IconListResponse iconListResponse = new IconListResponse();
        IconCriteria criteria = new IconCriteria();
        criteria.setNames(List.of("prime:abc"));

        mockServerClient.when(request().withPath("/internal/icons/theme1").withMethod(HttpMethod.POST)
                .withBody(JsonBody.json(criteria)))
                .withId("mock")
                .respond(httpRequest -> response().withStatusCode(Response.Status.OK.getStatusCode())
                        .withContentType(MediaType.APPLICATION_JSON)
                        .withBody(JsonBody.json(iconListResponse)));

        IconCriteriaDTO criteriaDTO = new IconCriteriaDTO();
        criteriaDTO.setNames(List.of("prime:abc"));
        var output = given()
                .when()
                .auth().oauth2(keycloakClient.getAccessToken(USER))
                .header(APM_HEADER_PARAM, USER)
                .contentType(APPLICATION_JSON)
                .body(criteriaDTO)
                .pathParam("refId", "theme1")
                .post("/icons/{refId}")
                .then()
                .statusCode(Response.Status.OK.getStatusCode())
                .contentType(APPLICATION_JSON)
                .extract().as(IconListResponseDTO.class);

        Assertions.assertNotNull(output);
        mockServerClient.clear("mock");
    }
}
