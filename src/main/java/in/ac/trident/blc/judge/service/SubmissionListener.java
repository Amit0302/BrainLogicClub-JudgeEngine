package in.ac.trident.blc.judge.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import in.ac.trident.blc.judge.config.RabbitMQConfig;
import in.ac.trident.blc.judge.dto.JudgeRequestDTO;
import in.ac.trident.blc.judge.dto.JudgeResponseDTO;

@Component
public class SubmissionListener {
	private static final Logger logger = LoggerFactory.getLogger(SubmissionListener.class);

	@Autowired
	private JudgeService judgeService;

	@Autowired
	private RestTemplate restTemplate;

	@Value("${main.app.url}") // Configure in application.properties
	private String mainAppUrl;

	@RabbitListener(queues = RabbitMQConfig.QUEUE_NAME)
	public void handleMessage(JudgeRequestDTO requestDTO) {
		try {
			logger.info("Processing submission {}", requestDTO.getSubmissionId());

			// 1. Execute the code
			JudgeResponseDTO response = judgeService.executeCode(requestDTO);
			response.setSubmissionId(requestDTO.getSubmissionId());

			// 2. Prepare callback
			HttpHeaders headers = new HttpHeaders();
			headers.setContentType(MediaType.APPLICATION_JSON);

			// Add these required headers for cross-service communication
			headers.set("X-Requested-With", "XMLHttpRequest");
			headers.set("X-Forwarded-Host", "judge-service");

			HttpEntity<JudgeResponseDTO> requestEntity = new HttpEntity<>(response, headers);

			// 3. Send with detailed error handling
			ResponseEntity<String> result = restTemplate.exchange(mainAppUrl + "/student/api/callback/result",
					HttpMethod.POST, requestEntity, String.class);

			logger.info("Callback result: {}", result.getStatusCode());

		} catch (Exception e) {
			logger.error("Failed to process submission {}: {}", requestDTO.getSubmissionId(), e.getMessage());
		}
	}
}