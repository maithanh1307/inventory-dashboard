package com.vehicle.inventory.inventory.repository;

import com.vehicle.inventory.inventory.entity.Vehicle;
import com.vehicle.inventory.inventory.entity.VehicleStatus;


import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface VehicleRepository extends JpaRepository<Vehicle, Long>, JpaSpecificationExecutor<Vehicle> {

    // A vehicle is only visible through its own dealership (EC-20).
    Optional<Vehicle> findByIdAndDealershipId(Long id, Long dealershipId);

    Page<Vehicle> findByDealershipIdAndStatusIn(Long dealershipId,
                                                Collection<VehicleStatus> statuses,
                                                Pageable pageable);

    boolean existsByVin(String vin);

    @Lock(LockModeType.OPTIMISTIC)
    @Query("select v from Vehicle v where v.id = :id and v.dealershipId = :dealershipId")
    Optional<Vehicle> findForActionByIdAndDealershipId(@Param("id") Long id,
                                                       @Param("dealershipId") Long dealershipId);

    long countByStatusInAndStockInDateBefore(Collection<VehicleStatus> statuses, LocalDate date);

    @Query(value = """
            SELECT CAST(AVG(GREATEST(DATEDIFF(:today, stock_in_date), 0)) AS DOUBLE)
            FROM vehicle
            WHERE dealership_id = :dealershipId AND status IN (:statuses)
            """, nativeQuery = true)
    Double averageAgeInDays(@Param("dealershipId") Long dealershipId,
                            @Param("statuses") Collection<String> statuses,
                            @Param("today") LocalDate today);

    @Query("""
            select distinct v.make as make, v.model as model
            from Vehicle v
            where v.dealershipId = :dealershipId and v.status in :statuses
            order by v.make, v.model
            """)
    List<MakeModelView> findDistinctMakeModels(@Param("dealershipId") Long dealershipId,
                                               @Param("statuses") Collection<VehicleStatus> statuses);

    interface MakeModelView {
        String getMake();

        String getModel();
    }
}

