package ee.ria.govsso.enduserselfservice.controller;

import ee.ria.govsso.enduserselfservice.BaseTest;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;

class IndexControllerTest extends BaseTest {

    @Test
    void index_WhenAcceptLanguageHeaderContainsManyLocales_ReturnsOk() {
        // Tomcat rejects Accept-Language headers with more than 10 locales by default (maxLocaleCount).
        given()
                .header("Accept-Language", "et-EE,et;q=0.9,en-US;q=0.8,en;q=0.7,ru-RU;q=0.6,ru;q=0.5,fi-FI;q=0.4,fi;q=0.3,de-DE;q=0.2,de;q=0.1,fr;q=0.1,sv;q=0.1")
                .when()
                .get("/")
                .then()
                .assertThat()
                .statusCode(200);
    }
}
