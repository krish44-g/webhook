package com.webhook.app.service;

import com.webhook.app.model.SolutionRequest;
import com.webhook.app.model.WebhookRequest;
import com.webhook.app.model.WebhookResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

@Service
public class WebhookService {
    
    private static final Logger logger = LoggerFactory.getLogger(WebhookService.class);
    
    @Autowired
    private RestTemplate restTemplate;
    
    @Autowired
    private SqlSolverService sqlSolverService;
    
    @Value("${app.api.base-url}")
    private String baseUrl;
    
    @Value("${app.api.generate-webhook}")
    private String generateWebhookPath;
    
    @Value("${app.api.test-webhook}")
    private String testWebhookPath;
    
    @Value("${app.user.name}")
    private String userName;
    
    @Value("${app.user.regNo}")
    private String userRegNo;
    
    @Value("${app.user.email}")
    private String userEmail;
    
    /**
     * Execute the complete webhook flow
     */
    public void executeWebhookFlow() {
        try {
            logger.info("=".repeat(60));
            logger.info("Starting Webhook Flow");
            logger.info("=".repeat(60));
            
            // Step 1: Generate webhook
            WebhookResponse webhookResponse = generateWebhook();
            
            if (webhookResponse == null) {
                logger.error("Failed to generate webhook. Exiting.");
                return;
            }
            
            logger.info("Webhook URL: {}", webhookResponse.getWebhook());
            logger.info("Access Token received: {}...", 
                       webhookResponse.getAccessToken() != null ? 
                       webhookResponse.getAccessToken().substring(0, Math.min(20, webhookResponse.getAccessToken().length())) : "null");
            
            // Step 2: Solve SQL problem
            String sqlSolution = sqlSolverService.solveSqlProblem(userRegNo, webhookResponse.getQuestion());
            
            // Step 3: Submit solution
            boolean submitted = submitSolution(webhookResponse.getAccessToken(), sqlSolution);
            
            if (submitted) {
                logger.info("=".repeat(60));
                logger.info("Webhook flow completed successfully!");
                logger.info("=".repeat(60));
            } else {
                logger.error("Failed to submit solution");
            }
            
        } catch (Exception e) {
            logger.error("Error in webhook flow: {}", e.getMessage(), e);
        }
    }
    
    /**
     * Step 1: Generate webhook by calling the API
     */
    private WebhookResponse generateWebhook() {
        try {
            String url = baseUrl + generateWebhookPath;
            logger.info("Step 1: Generating webhook");
            logger.info("POST Request URL: {}", url);
            
            WebhookRequest request = new WebhookRequest(userName, userRegNo, userEmail);
            
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            
            HttpEntity<WebhookRequest> entity = new HttpEntity<>(request, headers);
            
            logger.info("Request Body: name={}, regNo={}, email={}", userName, userRegNo, userEmail);
            
            ResponseEntity<WebhookResponse> response = restTemplate.exchange(
                url,
                HttpMethod.POST,
                entity,
                WebhookResponse.class
            );
            
            if (response.getStatusCode() == HttpStatus.OK) {
                logger.info("Webhook generated successfully");
                return response.getBody();
            } else {
                logger.error("Failed to generate webhook. Status: {}", response.getStatusCode());
                return null;
            }
            
        } catch (Exception e) {
            logger.error("Error generating webhook: {}", e.getMessage(), e);
            return null;
        }
    }
    
    /**
     * Step 3: Submit the SQL solution
     */
    private boolean submitSolution(String accessToken, String sqlQuery) {
        try {
            String url = baseUrl + testWebhookPath;
            logger.info("Step 3: Submitting solution");
            logger.info("POST Request URL: {}", url);
            
            SolutionRequest request = new SolutionRequest(sqlQuery);
            
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set("Authorization", accessToken);
            
            HttpEntity<SolutionRequest> entity = new HttpEntity<>(request, headers);
            
            logger.info("SQL Solution: {}", sqlQuery);
            
            ResponseEntity<String> response = restTemplate.exchange(
                url,
                HttpMethod.POST,
                entity,
                String.class
            );
            
            logger.info("Response Status: {}", response.getStatusCode());
            logger.info("Response Body: {}", response.getBody());
            
            return response.getStatusCode() == HttpStatus.OK;
            
        } catch (Exception e) {
            logger.error("Error submitting solution: {}", e.getMessage(), e);
            return false;
        }
    }
}
