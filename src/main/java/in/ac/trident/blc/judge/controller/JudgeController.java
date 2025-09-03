package in.ac.trident.blc.judge.controller;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import in.ac.trident.blc.judge.config.RabbitMQConfig;
import in.ac.trident.blc.judge.dto.JudgeRequestDTO;

@RestController
@RequestMapping("/api/v1/judge")
public class JudgeController {

	@Autowired
	private RabbitTemplate rabbitTemplate;

	@PostMapping("/execute")
	public ResponseEntity<String> handleCodeExecution(@RequestBody JudgeRequestDTO requestDTO) {
		try {

			rabbitTemplate.convertAndSend(RabbitMQConfig.QUEUE_NAME, requestDTO);

			return ResponseEntity.ok("Submission received and queued for judging.");

		} catch (Exception e) {
			e.printStackTrace();

			return ResponseEntity.status(500).body("Error queuing submission.");
		}
	}
}
