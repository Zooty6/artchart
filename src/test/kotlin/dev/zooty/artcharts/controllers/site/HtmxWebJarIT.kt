package dev.zooty.artcharts.controllers.site

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.test.web.servlet.client.RestTestClient
import org.springframework.test.web.servlet.client.expectBody
import java.nio.file.Files
import java.nio.file.Path

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = [
    "spring.datasource.url=jdbc:hsqldb:mem:htmx-webjar-test",
    "spring.datasource.driver-class-name=org.hsqldb.jdbc.JDBCDriver",
    "spring.jpa.database-platform=org.hibernate.dialect.HSQLDialect",
    "spring.jpa.hibernate.ddl-auto=create-drop",
    "spring.datasource.dbcp2.default-read-only=false",
    "artcharts.currencyapi.apiKey=test-key",
])
@AutoConfigureRestTestClient
class HtmxWebJarIT {
    @Autowired
    private lateinit var restTestClient: RestTestClient

    @Test
    fun `pages referencing htmx load the script from the configured webjar version`() {
        val htmxVersion = Files.readString(Path.of("pom.xml"))
            .let { pom -> Regex("<htmx\\.version>([^<]+)</htmx\\.version>").find(pom)?.groupValues?.get(1) }
            ?: error("Could not find htmx.version in pom.xml")
        val htmxScriptPath = "/webjars/htmx.org/$htmxVersion/dist/htmx.min.js"
        val pages = listOf(
            "/",
            "/site/arts",
            "/site/arts/new",
            "/site/artists/new",
            "/site/wips/new",
            "/site/charts",
        )

        pages.forEach { page ->
            restTestClient.get()
                .uri(page)
                .exchange()
                .expectStatus().isOk
                .expectBody<String>()
                .value { html ->
                    assertThat(html)
                        .describedAs("HTMX script reference on $page")
                        .contains("src=\"$htmxScriptPath\"")
                }
        }

        restTestClient.get()
            .uri(htmxScriptPath)
            .exchange()
            .expectStatus().isOk
            .expectHeader().contentTypeCompatibleWith("text/javascript")
            .expectBody<String>()
            .value { script -> assertThat(script).contains("htmx") }
    }
}
