package com.denmentor.service;

import com.denmentor.entity.Branch;
import com.denmentor.entity.BranchService;
import com.denmentor.entity.DentalService;
import com.denmentor.entity.Treatment;
import com.denmentor.repository.BranchServiceRepository;
import com.denmentor.repository.DentalServiceRepository;
import com.denmentor.repository.TreatmentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class OrganizationBootstrapHelper {

    private final DentalServiceRepository dentalServiceRepository;
    private final BranchServiceRepository branchServiceRepository;
    private final TreatmentRepository treatmentRepository;

    private record DefaultCatalogItem(String name, String category, BigDecimal price, int duration) {}

    private static final List<DefaultCatalogItem> DEFAULT_CATALOG = List.of(
            new DefaultCatalogItem("Consultation", "General", BigDecimal.valueOf(500), 20),
            new DefaultCatalogItem("Teeth Cleaning", "Preventive", BigDecimal.valueOf(1200), 30),
            new DefaultCatalogItem("Root Canal Treatment", "Endodontics", BigDecimal.valueOf(4500), 60),
            new DefaultCatalogItem("Tooth Extraction", "Oral Surgery", BigDecimal.valueOf(1500), 30),
            new DefaultCatalogItem("Dental Filling", "Restorative", BigDecimal.valueOf(1200), 30),
            new DefaultCatalogItem("Teeth Whitening", "Cosmetic", BigDecimal.valueOf(6000), 45),
            new DefaultCatalogItem("Dental Implant", "Implantology", BigDecimal.valueOf(25000), 90),
            new DefaultCatalogItem("Braces", "Orthodontics", BigDecimal.valueOf(30000), 45),
            new DefaultCatalogItem("Crown and Bridge", "Prosthodontics", BigDecimal.valueOf(5500), 45)
    );

    public void seedDefaultsForOrganizationAndBranch(UUID organizationId, Branch mainBranch) {
        if (dentalServiceRepository.findAllByOrganizationIdAndDeletedAtIsNullOrderByCategoryAscNameAsc(organizationId).isEmpty()) {
            for (DefaultCatalogItem item : DEFAULT_CATALOG) {
                DentalService ds = new DentalService();
                ds.setOrganizationId(organizationId);
                ds.setName(item.name());
                ds.setCategory(item.category());
                ds.setDefaultPrice(item.price());
                ds.setDurationMinutes(item.duration());
                ds.setActive(true);
                ds = dentalServiceRepository.save(ds);

                if (mainBranch != null) {
                    BranchService bs = new BranchService();
                    bs.setOrganizationId(organizationId);
                    bs.setBranch(mainBranch);
                    bs.setDentalService(ds);
                    bs.setPrice(item.price());
                    bs.setDurationMinutes(item.duration());
                    bs.setAvailable(true);
                    branchServiceRepository.save(bs);
                }
            }
        }

        if (treatmentRepository.findAllByOrganizationIdAndDeletedAtIsNullOrderByCategoryAscNameAsc(organizationId).isEmpty()) {
            for (DefaultCatalogItem item : DEFAULT_CATALOG) {
                Treatment t = new Treatment();
                t.setOrganizationId(organizationId);
                t.setName(item.name());
                t.setCategory(item.category());
                t.setDefaultCost(item.price());
                t.setCustom(false);
                t.setActive(true);
                treatmentRepository.save(t);
            }
        }
    }

    public void attachExistingServicesToNewBranch(UUID organizationId, Branch branch) {
        List<DentalService> services = dentalServiceRepository
                .findAllByOrganizationIdAndDeletedAtIsNullOrderByCategoryAscNameAsc(organizationId);
        for (DentalService ds : services) {
            BranchService bs = new BranchService();
            bs.setOrganizationId(organizationId);
            bs.setBranch(branch);
            bs.setDentalService(ds);
            bs.setPrice(ds.getDefaultPrice());
            bs.setDurationMinutes(ds.getDurationMinutes());
            bs.setAvailable(true);
            branchServiceRepository.save(bs);
        }
    }
}

