package com.medtrack.notification.client;

import com.medtrack.notification.dto.BatchResponseDTO;
import com.medtrack.notification.dto.DrugResponseDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@FeignClient(name = "inventory-client", url = "${notification.inventory-service.url:http://localhost:8081}")
public interface InventoryClient {

    @GetMapping("/api/batches/expiring")
    List<BatchResponseDTO> getExpiringBatches(@RequestParam("days") int days);

    @GetMapping("/api/drugs/low-stock")
    List<DrugResponseDTO> getLowStockDrugs();
}
