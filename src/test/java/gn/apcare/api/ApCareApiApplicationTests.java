package gn.apcare.api;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.http.MediaType;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Testcontainers
@AutoConfigureMockMvc
class ApCareApiApplicationTests {

	@Container
	@ServiceConnection
	static final PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine");

	@Autowired
	MockMvc mockMvc;

	@Test
	void contextLoads() {
	}

	@Test
	void exposesSeededCatalog() throws Exception {
		mockMvc.perform(get("/api/v1/public/categories"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].slug").exists());

		mockMvc.perform(get("/api/v1/public/products").param("category", "visage"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.totalElements").value(3))
				.andExpect(jsonPath("$.content[0].primaryImage.url").exists());

		mockMvc.perform(get("/api/v1/public/products/cerave-nettoyant-visage"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.brand").value("CeraVe"))
				.andExpect(jsonPath("$.available").value(true));
	}

	@Test
	void returnsFriendlyNotFoundError() throws Exception {
		mockMvc.perform(get("/api/v1/public/products/inconnu"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("NOT_FOUND"));
	}

	@Test
	void completesAuthenticationLifecycle() throws Exception {
		var registration = mockMvc.perform(post("/api/v1/auth/register")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"firstName":"Aminata","lastName":"Camara","phone":"+224620000001","email":"aminata@example.com","password":"Soin2026!"}
						"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.user.roles[0]").value("CLIENT"))
				.andReturn().getResponse().getContentAsString();

		String accessToken = JsonPath.read(registration, "$.accessToken");
		String refreshToken = JsonPath.read(registration, "$.refreshToken");

		mockMvc.perform(get("/api/v1/auth/me").header("Authorization", "Bearer " + accessToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.firstName").value("Aminata"));

		var refresh = mockMvc.perform(post("/api/v1/auth/refresh")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"refreshToken\":\"" + refreshToken + "\"}"))
				.andExpect(status().isOk())
				.andReturn().getResponse().getContentAsString();
		String rotatedRefreshToken = JsonPath.read(refresh, "$.refreshToken");

		mockMvc.perform(post("/api/v1/auth/refresh")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"refreshToken\":\"" + refreshToken + "\"}"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("INVALID_REFRESH_TOKEN"));

		mockMvc.perform(post("/api/v1/auth/logout")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"refreshToken\":\"" + rotatedRefreshToken + "\"}"))
				.andExpect(status().isNoContent());

		mockMvc.perform(post("/api/v1/auth/login")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"phone\":\"+224620000001\",\"password\":\"Soin2026!\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.accessToken").isNotEmpty());
	}

}
