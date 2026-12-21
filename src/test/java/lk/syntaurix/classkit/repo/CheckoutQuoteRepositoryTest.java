package lk.syntaurix.classkit.repo;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import lk.syntaurix.classkit.entity.CheckoutQuote;
import lk.syntaurix.classkit.entity.Customer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import java.math.BigDecimal;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:checkout;MODE=MariaDB;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class CheckoutQuoteRepositoryTest {

    @Autowired private EntityManager em;
    @Autowired private CheckoutQuoteRepository quotes;

    @Test
    void locksTheOwnersQuoteBeforeCheckingConsumption() {
        Customer owner = Customer.builder().fullName("Test customer").build();
        em.persist(owner);
        quotes.saveAndFlush(CheckoutQuote.builder()
                .customer(owner).quoteToken("single-use").sourceType("CART")
                .deliveryZoneId(1L).subtotalLkr(BigDecimal.TEN)
                .shippingFeeLkr(BigDecimal.ZERO).totalLkr(BigDecimal.TEN)
                .linesSnapshotJson("[]").expiresAt(Instant.now().plusSeconds(600)).build());
        em.clear();

        assertThat(quotes.findByQuoteTokenAndCustomerId("single-use", owner.getId() + 1)).isEmpty();
        CheckoutQuote quote = quotes.findByQuoteTokenAndCustomerId("single-use", owner.getId()).orElseThrow();
        assertThat(em.getLockMode(quote)).isEqualTo(LockModeType.PESSIMISTIC_WRITE);

        quote.setConsumed(true);
        em.flush();
        em.clear();
        assertThat(quotes.findByQuoteTokenAndCustomerId("single-use", owner.getId())
                .orElseThrow().isConsumed()).isTrue();
    }
}
