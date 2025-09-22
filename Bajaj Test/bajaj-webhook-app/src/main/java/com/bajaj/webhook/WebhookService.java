package com.bajaj.webhook;

import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.http.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Service
public class WebhookService {
    
    private static final Logger logger = LoggerFactory.getLogger(WebhookService.class);
    private static final String WEBHOOK_GENERATE_URL = "https://bfhldevapigw.healthrx.co.in/hiring/generateWebhook/JAVA";
    private static final String WEBHOOK_SUBMIT_URL = "https://bfhldevapigw.healthrx.co.in/hiring/testWebhook/JAVA";
    
    private final RestTemplate restTemplate;
    
    public WebhookService() {
        this.restTemplate = new RestTemplate();
    }
    
    public void executeWebhookFlow() {
        try {
            logger.info("Starting webhook flow...");
            
            // Step 1: Generate webhook
            WebhookResponse webhookResponse = generateWebhook();
            
            if (webhookResponse != null) {
                logger.info("Webhook generated successfully");
                logger.info("Webhook URL: {}", webhookResponse.getWebhook());
                
                // Step 2: Determine question based on regNo
                String regNo = "REG12347";  // TODO: CHANGE THIS TO YOUR REGISTRATION NUMBER
                int lastTwoDigits = Integer.parseInt(regNo.substring(regNo.length() - 2));
                boolean isOdd = lastTwoDigits % 2 == 1;
                
                logger.info("Registration number: {}, Last two digits: {}, Question type: {}", 
                           regNo, lastTwoDigits, isOdd ? "Odd (Question 1)" : "Even (Question 2)");
                
                // Step 3: Get SQL solution based on question type
                String sqlQuery = getSqlSolution(isOdd);
                
                // Step 4: Submit solution
                submitSolution(sqlQuery, webhookResponse.getAccessToken());
                
            } else {
                logger.error("Failed to generate webhook");
            }
            
        } catch (Exception e) {
            logger.error("Error in webhook flow: ", e);
        }
    }
    
    private WebhookResponse generateWebhook() {
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            
            WebhookRequest request = new WebhookRequest();
            request.setName("John Doe");          
            request.setRegNo("REG12347");              
            request.setEmail("john@example.com"); 
            
            HttpEntity<WebhookRequest> entity = new HttpEntity<>(request, headers);
            
            ResponseEntity<WebhookResponse> response = restTemplate.exchange(
                WEBHOOK_GENERATE_URL, 
                HttpMethod.POST, 
                entity, 
                WebhookResponse.class
            );
            
            return response.getBody();
            
        } catch (Exception e) {
            logger.error("Error generating webhook: ", e);
            return null;
        }
    }
    
    private String getSqlSolution(boolean isOdd) {
        if (isOdd) {
            // Question 1 (Odd): Find highest salary NOT paid on 1st day of month with employee details
            logger.info("Solving Question 1 (Odd last digits) - Highest salary not on 1st day");
            return "SELECT " +
                   "p.AMOUNT as SALARY, " +
                   "CONCAT(e.FIRST_NAME, ' ', e.LAST_NAME) as NAME, " +
                   "TIMESTAMPDIFF(YEAR, e.DOB, CURDATE()) as AGE, " +
                   "d.DEPARTMENT_NAME " +
                   "FROM PAYMENTS p " +
                   "JOIN EMPLOYEE e ON p.EMP_ID = e.EMP_ID " +
                   "JOIN DEPARTMENT d ON e.DEPARTMENT = d.DEPARTMENT_ID " +
                   "WHERE DAY(p.PAYMENT_TIME) != 1 " +
                   "ORDER BY p.AMOUNT DESC " +
"LIMIT 1;";
        } else {
            // Question 2 (Even): Count younger employees in same department for each employee
            logger.info("Solving Question 2 (Even last digits) - Younger employees count by department");
            return "SELECT " +
                   "e1.EMP_ID, " +
                   "e1.FIRST_NAME, " +
                   "e1.LAST_NAME, " +
                   "d.DEPARTMENT_NAME, " +
                   "COUNT(e2.EMP_ID) as YOUNGER_EMPLOYEES_COUNT " +
                   "FROM EMPLOYEE e1 " +
                   "JOIN DEPARTMENT d ON e1.DEPARTMENT = d.DEPARTMENT_ID " +
                   "LEFT JOIN EMPLOYEE e2 ON e1.DEPARTMENT = e2.DEPARTMENT AND e2.DOB > e1.DOB " +
                   "GROUP BY e1.EMP_ID, e1.FIRST_NAME, e1.LAST_NAME, d.DEPARTMENT_NAME " +
                   "ORDER BY e1.EMP_ID DESC;";
        }
    }
    
    private void submitSolution(String sqlQuery, String accessToken) {
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set("Authorization", accessToken);
            
            SolutionRequest solutionRequest = new SolutionRequest();
            solutionRequest.setFinalQuery(sqlQuery);
            
            HttpEntity<SolutionRequest> entity = new HttpEntity<>(solutionRequest, headers);
            
            ResponseEntity<String> response = restTemplate.exchange(
                WEBHOOK_SUBMIT_URL,
                HttpMethod.POST,
                entity,
                String.class
            );
            
            logger.info("Solution submitted successfully. Response: {}", response.getBody());
            
        } catch (Exception e) {
            logger.error("Error submitting solution: ", e);
        }
    }
}
