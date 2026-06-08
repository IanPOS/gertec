package br.com.ianpos.gertec;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

/**
 * Verifica que o contexto Spring sobe corretamente no profile dev.
 */
@SpringBootTest
@ActiveProfiles("dev")
class ApplicationTests {

	@Test
	void contextLoads() {
		// Se o contexto subir sem exceções, o teste passa
	}

}
