package com.example.demo.service;

import com.example.demo.model.Prescription;
import com.example.demo.repo.PrescriptionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class PrescriptionService {

	private final PrescriptionRepository repository;

	public PrescriptionService(PrescriptionRepository repository) {
		this.repository = repository;
	}

	/**
	 * Save a batch of prescriptions in a single transaction.
	 */
	@Transactional
	public void saveAll(List<Prescription> items) {
		repository.saveAll(items);
	}
}