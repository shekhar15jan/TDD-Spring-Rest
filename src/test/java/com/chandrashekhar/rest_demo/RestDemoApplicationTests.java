package com.chandrashekhar.rest_demo;

import com.chandrashekhar.rest_demo.domain.CashCard;
import com.jayway.jsonpath.DocumentContext;
import com.jayway.jsonpath.JsonPath;
import net.minidev.json.JSONArray;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.annotation.DirtiesContext;

import java.net.URI;
import java.util.List;

import static org.assertj.core.api.Assertions.as;
import  static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class RestDemoApplicationTests {

	@Autowired
	TestRestTemplate restTemplate;

	@Test
	void shouldReturnACashCardWhenDataIsSaved() {
		ResponseEntity<String> response = restTemplate
				.withBasicAuth("sarah1","abc123")
				.getForEntity("/cashcards/99",String.class);
		assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);


		DocumentContext documentContext = JsonPath.parse(response.getBody());
		Number id = documentContext.read("$.id");
		assertThat(id).isNotNull();
		assertThat(id).isEqualTo(99);

		Double amount = documentContext.read("$.amount");
		assertThat(amount).isNotNull();
		assertThat(amount).isEqualTo(123.45);
	}
	@Test
	void shouldNotReturnACashCardWithAnUnknownId(){
		ResponseEntity<String> response = restTemplate
				.withBasicAuth("sarah1","abc123")
				.getForEntity("/cashcards/1000",String.class);
		assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
		assertThat(response.getBody()).isBlank();
	}

	@Test
	@DirtiesContext
	void shouldCreateANewCashCard(){
		CashCard newCashCard = new CashCard(null, 250.0, null);//original scenario
	//	CashCard newCashCard = new CashCard(44L, 250.0);//ID exists scenario
		ResponseEntity<Void> createResponse = restTemplate
				.withBasicAuth("sarah1","abc123")
				.postForEntity("/cashcards",newCashCard, Void.class);
		assertThat(createResponse.getStatusCode()).isEqualTo(HttpStatus.CREATED);
		URI locationOfNewCasCard = createResponse.getHeaders().getLocation();
		ResponseEntity<String> getResponse = restTemplate
				.withBasicAuth("sarah1","abc123")
				.getForEntity(locationOfNewCasCard, String.class);
		assertThat(getResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
		DocumentContext documentContext = JsonPath.parse(getResponse.getBody());
		Number id = documentContext.read("$.id");
		Double amount = documentContext.read("$.amount");
		assertThat(id).isNotNull();
		assertThat(amount).isEqualTo(250.0);
	}
	@Test
	void shouldReturnAllCashCardWhenListIsRequired(){
		ResponseEntity<String> response = restTemplate
				.withBasicAuth("sarah1","abc123")
				.getForEntity("/cashcards", String.class);
		assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
		DocumentContext documentContext = JsonPath.parse(response.getBody());
		JSONArray ids = documentContext.read("$..id");
		assertThat(ids).containsExactlyInAnyOrder(99,100,101);
		int cashCardsCount = documentContext.read("$.length()");
		assertThat(cashCardsCount).isEqualTo(3);
		JSONArray amounts = documentContext.read("$..amount");
		assertThat(amounts).containsExactlyInAnyOrder(123.45, 1.0, 150.00);
	}

	@Test
	void shouldReturnPageOfCashCard(){
		ResponseEntity<String> response = restTemplate
				.withBasicAuth("sarah1","abc123")
				.getForEntity("/cashcards?page=0&size=1", String.class);
		assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
		DocumentContext documentContext = JsonPath.parse(response.getBody());
		JSONArray page = documentContext.read("$[*]");
		assertThat(page.size()).isEqualTo(1);
	}

	@Test
	void shouldReturnASortedPageOfCashCards(){
		ResponseEntity<String> response = restTemplate
				.withBasicAuth("sarah1","abc123")
				.getForEntity("/cashcards?page=0&size=1&sort=amount,desc",String.class);
		assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK); //check if status is OK
		DocumentContext documentContext = JsonPath.parse(response.getBody()); //get body data from response
		JSONArray page = documentContext.read("$[*]"); //read complete page
		assertThat(page.size()).isEqualTo(1); //check page size
		double amount =documentContext.read("$[0].amount"); // get amount of first element
		assertThat(amount).isEqualTo(150.00);
	}
	@Test
	void shouldReturnASortedPageOfCashCardsWithNoParametersAndUseDefaultValues(){
		ResponseEntity<String> response = restTemplate
				.withBasicAuth("sarah1","abc123")
				.getForEntity("/cashcards",String.class);
		assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK); //successful response
		DocumentContext documentContext = JsonPath.parse(response.getBody());
		JSONArray page = documentContext.read("$[*]");
		assertThat(page.size()).isEqualTo(3);

		JSONArray amounts = documentContext.read("$..amount");
		assertThat(amounts).containsExactly(1.0,123.45,150.00);

	}
	@Test
	void shouldNotReturnACashCardWhenUsingBadCredentials(){
		ResponseEntity<String> response = restTemplate
				.withBasicAuth("BAD-USER","abc123")
				.getForEntity("/cashcards/99", String.class);
		assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
		response = restTemplate.withBasicAuth("sarah1","BAD-PASSWORD")
				.getForEntity("/cashcards",String.class);
		assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
	}

	@Test
	void souldRejectUsersWhoAreNotCardOwners(){
		ResponseEntity<String> response = restTemplate
				.withBasicAuth("hank-owns-no-cards","qrs456")
				.getForEntity("/cashcards/99",String.class);
		assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
	}
	@Test
	void shouldNotAllowAccessToCashCardsTheyDoNotOwn(){
		ResponseEntity<String> response = restTemplate
				.withBasicAuth("sarah1","abc123")
				.getForEntity("/cashcards/102",String.class); //kumars data
		assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
	}

	@Test
	@DirtiesContext
	void shouldUpdateAnExistingCasCard(){
		CashCard cashCardUpdate = new CashCard(null,19.99,null); // get data to update
		HttpEntity<CashCard> request = new HttpEntity<>(cashCardUpdate); // create http request

		//Just Update record which will not return anything
		ResponseEntity<Void> response = restTemplate
				.withBasicAuth("sarah1","abc123")
						.exchange("/cashcards/99", HttpMethod.PUT, request, Void.class);// for put method with exchange
		assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT); //verify proper HTTP status

		//Return the response for updated records
		ResponseEntity<String> getResponse = restTemplate
				.withBasicAuth("sarah1","abc123")
				.getForEntity("/cashcards/99",String.class);
		DocumentContext documentContext = JsonPath.parse(getResponse.getBody()); //verify proper response body
		Number id = documentContext.read("$.id"); //read id from json
		assertThat(id).isEqualTo(99); // verify proper id
		Double amount = documentContext.read("$.amount"); //read updated amount
		assertThat(amount).isEqualTo(19.99); //verify proper amount
	}
	@Test
	@DirtiesContext
	void shouldNotUpdateACashCardThatDoesNotExist(){
		CashCard unknowCashCard = new CashCard(null, 19.99, null);
		HttpEntity<CashCard> request = new HttpEntity<>(unknowCashCard);
		ResponseEntity<Void> response = restTemplate
				.withBasicAuth("sarah1","abc123")
				.exchange("/cashcards/9999",HttpMethod.PUT,request, Void.class);
		assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
	}
	@Test
	@DirtiesContext
	void shouldNotUpdateACashCardThatIsOwnedBySomeoneElse(){
		CashCard kumarsCard = new CashCard(null, 19.30, null);
		HttpEntity<CashCard> request = new HttpEntity<>(kumarsCard);
		ResponseEntity<Void> response = restTemplate
				.withBasicAuth("sarah1", "abc123")
				.exchange("/cashcards/102",HttpMethod.PUT,request,Void.class);
		assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
	}
	@Test
	@DirtiesContext
	void shouldDeleteAnExistingCashCard(){
		ResponseEntity<Void> response = restTemplate
				.withBasicAuth("sarah1", "abc123")
				.exchange("/cashcards/101", HttpMethod.DELETE,null, Void.class);
		assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);

		//Add following code
		ResponseEntity<String> getResponse = restTemplate
				.withBasicAuth("sarah1","abc123")
				.getForEntity("/cashcards/99", String.class);
		assertThat(getResponse.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);

	}
	@Test
	void shouldNotDeleteACashCardThatDoesNotExist(){
		ResponseEntity<Void> deleteResponse = restTemplate
				.withBasicAuth("sarah1", "abc123")
				.exchange("/cashcards/99999",HttpMethod.DELETE, null, Void.class);
		assertThat(deleteResponse.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
	}

	@Test
	void shouldNotAllowDeletionOfCashCardsTheyDoNotOwn(){
		ResponseEntity<Void> deleteResponse = restTemplate
				.withBasicAuth("sarah1", "abc123")
				.exchange("/cashcards/102",HttpMethod.DELETE, null,Void.class);
		assertThat(deleteResponse.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
	}
}