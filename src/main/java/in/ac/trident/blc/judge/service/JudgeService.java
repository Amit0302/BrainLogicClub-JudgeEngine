package in.ac.trident.blc.judge.service;

import in.ac.trident.blc.judge.dto.JudgeRequestDTO;
import in.ac.trident.blc.judge.dto.JudgeResponseDTO;

public interface JudgeService {

	JudgeResponseDTO executeCode(JudgeRequestDTO requestDTO);

}