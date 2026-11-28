package com.kisanunnati.api.repository;

import com.kisanunnati.api.entity.MarketPrice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Repository for MarketPrice entity operations supporting genuine AGMARKNET price records.
 */
@Repository
public interface MarketPriceRepository extends JpaRepository<MarketPrice, Long> {

    Optional<MarketPrice> findByCropAndVariety(String crop, String variety);

    List<MarketPrice> findByCrop(String crop);

    List<MarketPrice> findByMandi(String mandi);

    List<MarketPrice> findByState(String state);

    List<MarketPrice> findByDistrict(String district);

    List<MarketPrice> findByStateAndDistrict(String state, String district);

    @Query("SELECT m FROM MarketPrice m WHERE LOWER(m.crop) LIKE LOWER(CONCAT('%', :crop, '%'))")
    List<MarketPrice> searchByCrop(@Param("crop") String crop);

    @Query("SELECT m FROM MarketPrice m WHERE m.state = :state ORDER BY m.lastUpdated DESC")
    List<MarketPrice> findLatestPricesByState(@Param("state") String state);

    @Query("SELECT m FROM MarketPrice m WHERE m.crop = :crop AND m.state = :state ORDER BY m.lastUpdated DESC")
    List<MarketPrice> findByCropAndState(@Param("crop") String crop, @Param("state") String state);

    @Query("SELECT DISTINCT m.crop FROM MarketPrice m ORDER BY m.crop ASC")
    List<String> findDistinctCrops();

    @Query("SELECT DISTINCT m.state FROM MarketPrice m ORDER BY m.state ASC")
    List<String> findDistinctStates();

    @Query("SELECT m FROM MarketPrice m WHERE m.crop = :crop ORDER BY m.arrivalDate DESC, m.lastUpdated DESC")
    List<MarketPrice> findHistoricalByCrop(@Param("crop") String crop);
}
