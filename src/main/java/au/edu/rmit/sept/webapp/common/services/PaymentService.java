
/**
 * Service for handling Stripe payment integration and checkout session creation.
 */
package au.edu.rmit.sept.webapp.common.services;

import com.stripe.Stripe;
import com.stripe.model.checkout.Session;
import com.stripe.param.checkout.SessionCreateParams;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class PaymentService {


    /**
     * Constructs a PaymentService and sets the Stripe API key.
     * @param secretKey Stripe secret API key from configuration
     */
    public PaymentService(@Value("${stripe.secret.key}") String secretKey) {
        Stripe.apiKey = secretKey;
    }


    /**
     * Creates a Stripe checkout session for an event payment.
     * @param eventName Name of the event
     * @param amountCents Amount in cents (AUD)
     * @param successUrl URL to redirect to on successful payment
     * @param cancelUrl URL to redirect to if payment is cancelled
     * @return The Stripe checkout session URL
     * @throws Exception if session creation fails
     */
    public String createCheckoutSession(String eventName, long amountCents, String successUrl, String cancelUrl) throws Exception {
        SessionCreateParams params =
            SessionCreateParams.builder()
                .setMode(SessionCreateParams.Mode.PAYMENT)
                .setSuccessUrl(successUrl)
                .setCancelUrl(cancelUrl)
                .addLineItem(
                    SessionCreateParams.LineItem.builder()
                        .setQuantity(1L)
                        .setPriceData(
                            SessionCreateParams.LineItem.PriceData.builder()
                                .setCurrency("aud")
                                .setUnitAmount(amountCents)
                                .setProductData(
                                    SessionCreateParams.LineItem.PriceData.ProductData.builder()
                                        .setName(eventName)
                                        .build()
                                )
                                .build()
                        )
                        .build()
                )
                .build();

        Session session = Session.create(params);
        return session.getUrl();
    }
}
