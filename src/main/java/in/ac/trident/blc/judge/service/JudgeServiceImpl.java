package in.ac.trident.blc.judge.service;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import org.springframework.stereotype.Service;

import in.ac.trident.blc.judge.dto.JudgeRequestDTO;
import in.ac.trident.blc.judge.dto.JudgeResponseDTO;
import in.ac.trident.blc.judge.dto.TestCaseDTO;
import in.ac.trident.blc.judge.dto.TestResultDTO;

@Service
public class JudgeServiceImpl implements JudgeService {

	private static final String TEMP_DIR_PREFIX = "judge_run_";

	@Override
	public JudgeResponseDTO executeCode(JudgeRequestDTO requestDTO) {

		Path tempDir = null;
		try {
			tempDir = Files.createTempDirectory(TEMP_DIR_PREFIX + UUID.randomUUID());

			switch (requestDTO.getLanguage().toLowerCase()) {
			case "java":
				return executeJavaCode(requestDTO, tempDir);
			case "cpp":
				return executeCppCode(requestDTO, tempDir);
			case "python":
				return executePythonCode(requestDTO, tempDir);
			default:
				JudgeResponseDTO response = new JudgeResponseDTO();
				response.setOverallStatus("UNSUPPORTED_LANGUAGE");
				response.setCompileError("The selected language is not supported yet.");
				return response;
			}

		} catch (IOException | InterruptedException e) {
			e.printStackTrace();
			JudgeResponseDTO errorResponse = new JudgeResponseDTO();
			errorResponse.setOverallStatus("INTERNAL_ERROR");
			errorResponse.setCompileError("An internal server error occurred during execution.");
			return errorResponse;
		} finally {

			if (tempDir != null) {
				try {

					Files.walk(tempDir).sorted((p1, p2) -> -p1.compareTo(p2)).forEach(p -> {
						try {
							Files.delete(p);
						} catch (IOException e) {
						}
					});
				} catch (IOException e) {
					e.printStackTrace(); // Log cleanup failure
				}
			}
		}
	}

	private JudgeResponseDTO executeJavaCode(JudgeRequestDTO requestDTO, Path tempDir)
			throws IOException, InterruptedException {
		Path sourceFile = tempDir.resolve("Solution.java");
		Files.write(sourceFile, requestDTO.getSourceCode().getBytes());

		// Step 1: Compile the code
		ProcessBuilder compilePb = new ProcessBuilder("javac", sourceFile.toString());
		compilePb.directory(tempDir.toFile());
		Process compileProcess = compilePb.start();
		compileProcess.waitFor(10, TimeUnit.SECONDS);

		if (compileProcess.exitValue() != 0) {
			String compileError = streamToString(compileProcess.getErrorStream());
			String cleanedError = compileError.replace(tempDir.toString() + File.separator, "");
			JudgeResponseDTO response = new JudgeResponseDTO();
			response.setOverallStatus("COMPILATION_ERROR");
			response.setCompileError(cleanedError);
			return response;
		}

		// Step 2: Execute the compiled code against test cases
		return runExecutable(requestDTO, tempDir, "java", "Solution");
	}

	/**
	 * Compiles and runs C++ code.
	 */
	private JudgeResponseDTO executeCppCode(JudgeRequestDTO requestDTO, Path tempDir)
			throws IOException, InterruptedException {
		Path sourceFile = tempDir.resolve("solution.cpp");
		Files.write(sourceFile, requestDTO.getSourceCode().getBytes());

		String executableName = System.getProperty("os.name").toLowerCase().contains("win") ? "solution.exe"
				: "solution";
		Path executableFile = tempDir.resolve(executableName);

		// Step 1: Compile C++ code (e.g., g++ solution.cpp -o solution)
		ProcessBuilder compilePb = new ProcessBuilder("g++", sourceFile.toString(), "-o", executableFile.toString());
		compilePb.directory(tempDir.toFile());
		Process compileProcess = compilePb.start();
		compileProcess.waitFor(10, TimeUnit.SECONDS);

		if (compileProcess.exitValue() != 0) {
			String compileError = streamToString(compileProcess.getErrorStream());
			String cleanedError = compileError.replace(tempDir.toString() + File.separator, "");
			JudgeResponseDTO response = new JudgeResponseDTO();
			response.setOverallStatus("COMPILATION_ERROR");
			response.setCompileError(cleanedError);
			return response;
		}

		// Step 2: Execute the compiled executable
		return runExecutable(requestDTO, tempDir, executableFile.toAbsolutePath().toString());
	}

	/**
	 * Runs Python code (which is interpreted, not compiled).
	 */
	private JudgeResponseDTO executePythonCode(JudgeRequestDTO requestDTO, Path tempDir)
			throws IOException, InterruptedException {
		Path sourceFile = tempDir.resolve("solution.py");
		Files.write(sourceFile, requestDTO.getSourceCode().getBytes());

		// Python is interpreted, so we run it directly. Syntax errors will be caught as
		// Runtime Errors.
		return runExecutable(requestDTO, tempDir, "python3", sourceFile.toAbsolutePath().toString());
	}

	/**
	 * A generic helper method to run an executable or script against test cases.
	 * Used by Java, C++, and Python execution methods.
	 * 
	 * @param command The command to execute (e.g., "java", "Solution" or
	 *                "./solution.exe")
	 */
	private JudgeResponseDTO runExecutable(JudgeRequestDTO requestDTO, Path tempDir, String... command)
			throws IOException, InterruptedException {
		JudgeResponseDTO finalResponse = new JudgeResponseDTO();
		List<TestResultDTO> results = new ArrayList<>();
		boolean allAccepted = true;

		for (TestCaseDTO testCase : requestDTO.getTestCases()) {
			TestResultDTO result = new TestResultDTO();
			ProcessBuilder runPb = new ProcessBuilder(command);
			runPb.directory(tempDir.toFile());
			Process runProcess = runPb.start();
			long startTime = System.nanoTime();

			// Feed input to the process
			try (BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(runProcess.getOutputStream()))) {
				writer.write(testCase.getInput());
			}

			// Wait for the process to finish, with a timeout
			boolean finishedInTime = runProcess.waitFor(requestDTO.getTimeLimitSeconds(), TimeUnit.SECONDS);
			long endTime = System.nanoTime();
			result.setTime(((double) (endTime - startTime)) / 1_000_000_000.0);

			if (!finishedInTime) {
				runProcess.destroyForcibly();
				result.setStatus("TIME_LIMIT_EXCEEDED");
				allAccepted = false;
			} else {
				String runtimeError = streamToString(runProcess.getErrorStream());
				if (!runtimeError.isEmpty()) {
					result.setStatus("RUNTIME_ERROR");
					result.setError(runtimeError);
					allAccepted = false;
				} else {
					String output = streamToString(runProcess.getInputStream());
					result.setOutput(output.trim());
					// The core judging logic: compare outputs
					if (output.trim().equals(testCase.getExpectedOutput().trim())) {
						result.setStatus("Accepted");
					} else {
						result.setStatus("Wrong Answer");
						allAccepted = false;
					}
				}
			}
			results.add(result);
		}

		finalResponse.setResults(results);
		finalResponse.setOverallStatus(allAccepted ? "ACCEPTED" : "WRONG_ANSWER");
		return finalResponse;
	}

	/**
	 * Helper method to read an InputStream into a String.
	 */
	private String streamToString(InputStream stream) throws IOException {
		try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream))) {
			StringBuilder sb = new StringBuilder();
			String line;
			while ((line = reader.readLine()) != null) {
				sb.append(line).append("\n");
			}
			return sb.toString();
		}
	}
}
