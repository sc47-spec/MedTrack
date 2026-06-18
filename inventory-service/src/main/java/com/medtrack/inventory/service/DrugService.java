package com.medtrack.inventory.service;

import com.medtrack.inventory.dto.DrugRequestDTO;
import com.medtrack.inventory.dto.DrugResponseDTO;
import com.medtrack.inventory.entity.Batch;
import com.medtrack.inventory.entity.Drug;
import com.medtrack.inventory.exception.DrugNotFoundException;
import com.medtrack.inventory.repository.BatchRepository;
import com.medtrack.inventory.repository.DrugRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class DrugService {

    private final DrugRepository drugRepository;
    private final BatchRepository batchRepository;

    @Transactional(readOnly = true)
    public List<DrugResponseDTO> getAllDrugs() {
        return drugRepository.findAll().stream()
                .map(this::convertToResponseDTO)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public DrugResponseDTO getDrugById(Long id) {
        Drug drug = drugRepository.findById(id)
                .orElseThrow(() -> new DrugNotFoundException("Drug with ID " + id + " not found"));
        return convertToResponseDTO(drug);
    }

    @Transactional
    public DrugResponseDTO createDrug(DrugRequestDTO dto) {
        Drug drug = Drug.builder()
                .name(dto.getName())
                .category(dto.getCategory())
                .manufacturer(dto.getManufacturer())
                .minStockLevel(dto.getMinStockLevel())
                .build();
        Drug savedDrug = drugRepository.save(drug);
        return convertToResponseDTO(savedDrug);
    }

    @Transactional
    public DrugResponseDTO updateDrug(Long id, DrugRequestDTO dto) {
        Drug drug = drugRepository.findById(id)
                .orElseThrow(() -> new DrugNotFoundException("Drug with ID " + id + " not found"));

        drug.setName(dto.getName());
        drug.setCategory(dto.getCategory());
        drug.setManufacturer(dto.getManufacturer());
        drug.setMinStockLevel(dto.getMinStockLevel());

        Drug updatedDrug = drugRepository.save(drug);
        return convertToResponseDTO(updatedDrug);
    }

    @Transactional
    public void deleteDrug(Long id) {
        if (!drugRepository.existsById(id)) {
            throw new DrugNotFoundException("Drug with ID " + id + " not found");
        }
        drugRepository.deleteById(id);
    }

    @Transactional(readOnly = true)
    public List<DrugResponseDTO> getLowStockDrugs() {
        return drugRepository.findLowStockDrugs().stream()
                .map(this::convertToResponseDTO)
                .collect(Collectors.toList());
    }

    private DrugResponseDTO convertToResponseDTO(Drug drug) {
        int totalQuantity = batchRepository.findByDrugId(drug.getId()).stream()
                .mapToInt(Batch::getQuantity)
                .sum();

        return DrugResponseDTO.builder()
                .id(drug.getId())
                .name(drug.getName())
                .category(drug.getCategory())
                .manufacturer(drug.getManufacturer())
                .minStockLevel(drug.getMinStockLevel())
                .totalQuantity(totalQuantity)
                .build();
    }
}
