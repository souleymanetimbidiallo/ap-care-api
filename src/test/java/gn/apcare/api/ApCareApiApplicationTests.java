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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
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

	@Test
	void managesGuestCartAndValidatesStock() throws Exception {
		var added = mockMvc.perform(post("/api/v1/public/cart/items")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"productSlug\":\"cerave-nettoyant-visage\",\"quantity\":2}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.itemCount").value(2))
				.andExpect(jsonPath("$.subtotalGnf").value(240000))
				.andReturn().getResponse().getContentAsString();
		String cartToken = JsonPath.read(added, "$.token");

		mockMvc.perform(post("/api/v1/public/cart/items").header("X-Cart-Token", cartToken)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"productSlug\":\"cerave-nettoyant-visage\",\"quantity\":99}"))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("INSUFFICIENT_STOCK"));

		mockMvc.perform(patch("/api/v1/public/cart/items").header("X-Cart-Token", cartToken)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"productSlug\":\"cerave-nettoyant-visage\",\"quantity\":1}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.itemCount").value(1));

		mockMvc.perform(delete("/api/v1/public/cart/items").header("X-Cart-Token", cartToken)
				.param("productSlug", "cerave-nettoyant-visage"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.items").isEmpty());
	}

	@Test
	void createsAnIdempotentOrderFromCart() throws Exception {
		var registration = mockMvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON)
				.content("{\"firstName\":\"Fatou\",\"lastName\":\"Bah\",\"phone\":\"+224620000002\",\"password\":\"Soin2026!\"}"))
				.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
		String access = JsonPath.read(registration, "$.accessToken");
		var cart = mockMvc.perform(post("/api/v1/public/cart/items").contentType(MediaType.APPLICATION_JSON)
				.content("{\"productSlug\":\"cerave-nettoyant-visage\",\"quantity\":2}"))
				.andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
		String cartToken = JsonPath.read(cart, "$.token");
		String key = java.util.UUID.randomUUID().toString();
		String checkout = "{\"idempotencyKey\":\"" + key + "\",\"deliveryMode\":\"HOME_DELIVERY\",\"recipientName\":\"Fatou Bah\",\"recipientPhone\":\"+224620000002\",\"city\":\"Conakry\",\"district\":\"Ratoma\",\"addressLine\":\"Carrefour T5\"}";

		var first = mockMvc.perform(post("/api/v1/orders").header("Authorization", "Bearer " + access).header("X-Cart-Token", cartToken)
				.contentType(MediaType.APPLICATION_JSON).content(checkout))
				.andExpect(status().isCreated()).andExpect(jsonPath("$.subtotalGnf").value(240000))
				.andExpect(jsonPath("$.deliveryFeeGnf").value(20000)).andExpect(jsonPath("$.totalGnf").value(260000))
				.andReturn().getResponse().getContentAsString();
		String reference = JsonPath.read(first, "$.reference");

		mockMvc.perform(post("/api/v1/orders").header("Authorization", "Bearer " + access).header("X-Cart-Token", cartToken)
				.contentType(MediaType.APPLICATION_JSON).content(checkout))
				.andExpect(status().isCreated()).andExpect(jsonPath("$.reference").value(reference));
		mockMvc.perform(get("/api/v1/public/cart").header("X-Cart-Token", cartToken))
				.andExpect(status().isOk()).andExpect(jsonPath("$.items").isEmpty());

		mockMvc.perform(post("/api/v1/orders/{reference}/payments", reference)
				.header("Authorization", "Bearer " + access))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.provider").value("MOCK"))
				.andExpect(jsonPath("$.status").value("SUCCESS"))
				.andExpect(jsonPath("$.redirectUrl").value(org.hamcrest.Matchers.containsString("payment=success")));

		mockMvc.perform(get("/api/v1/orders/{reference}", reference).header("Authorization", "Bearer " + access))
				.andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CONFIRMED"));
	}

}
