package com.moviebooking.movie_booking_backend.payment;


import com.moviebooking.movie_booking_backend.exception.PaymentGatewayException;
import org.springframework.beans.factory.annotation.Value;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.util.HashMap;
import java.util.Map;

import static org.springframework.http.RequestEntity.post;

@Component
@Slf4j
public class RazorpayClient {

    private static final ParameterizedTypeReference<Map<String,Object>> MAP_TYPE=new ParameterizedTypeReference<>() {};

    private final String keyId;
    private final String keySecret;
    private final RestClient restClient;

    public RazorpayClient(
            @Value("${razorpay.key-id}") String keyId,
            @Value("${razorpay.key-secret}") String keySecret) {

        this.keyId = keyId;
        this.keySecret = keySecret;

        this.restClient = RestClient.builder()
                .baseUrl("https://api.razorpay.com/v1")
                .defaultHeaders(headers ->
                        headers.setBasicAuth(keyId, keySecret))
                .build();
    }
    public String getKeyId(){
        return keyId;
    }
    public Map<String,Object> createOrder(long amountPaise, String receipt, Map<String,String>notes){
        Map<String,Object> body =new HashMap<>();
        body.put("amount",amountPaise);
        body.put("currency","INR");
        body.put("receipt",receipt);
        body.put("notes",notes);
        return post("/orders",body);
    }

    public Map<String,Object> fetchPayment(String paymentId){
        ensureConfigured();
        try{
            return restClient.get().uri("/payments/{id}",paymentId).retrieve().body(MAP_TYPE);
        }catch(RestClientResponseException e){
            log.warn("Razorpay error body: {}", e.getResponseBodyAsByteArray());
            throw new PaymentGatewayException("Razorpay rejected the request (HTTP " + e.getStatusCode().value() + ")",e);
        }catch(RestClientException e){
            throw new PaymentGatewayException("Could not reach Razorpay",e);
        }
    }
    public Map<String, Object> capturePayment(
            String paymentId,
            long amountPaise) {

        Map<String, Object> body = new HashMap<>();
        body.put("amount", amountPaise);
        body.put("currency", "INR");

        return post("/payments/" + paymentId + "/capture", body);
    }
    public Map<String, Object> refundPayment(String paymentId,long amountPaise,Map<String,String>notes){
        Map<String,Object> body = new HashMap<>();
        body.put("amount",amountPaise);
        body.put("notes",notes);
        return post("/payments/"+paymentId+"/refund",body);
    }
    private Map<String,Object> post(String path,Map<String,Object>body){
        ensureConfigured();
        try{
            return restClient.post()
                    .uri(path)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(MAP_TYPE);
        } catch (RestClientResponseException e){
            log.warn("Razorpay error body: {}",e.getResponseBodyAsString());
            throw new PaymentGatewayException("Razorpay rejected the request (HTTP " + e.getStatusCode().value() + ")",e);
        } catch (RestClientException e) {
            throw new PaymentGatewayException("Could not reach Razorpay " , e);
        }
    }
    private void ensureConfigured() {
        if (keyId == null || keyId.isBlank()
                || keySecret == null || keySecret.isBlank()) {

            throw new PaymentGatewayException(
                    "Razorpay keys are not configured"
            );
        }
    }
}
