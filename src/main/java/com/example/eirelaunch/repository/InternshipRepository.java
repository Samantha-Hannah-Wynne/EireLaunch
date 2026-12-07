package com.example.eirelaunch.repository;

import com.example.eirelaunch.model.Internship;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

// Spring provides methods such as findAll(), findById() and save().
public interface InternshipRepository extends JpaRepository<Internship, Long> {

    // A blank filter means show all; otherwise both filters must match.
    @Query("""
            select i from Internship i
            where i.closed = false
              and (:keyword = ''
                   or locate(lower(:keyword), lower(i.title)) > 0
                   or locate(lower(:keyword), lower(i.company)) > 0)
              and (:location = '' or lower(i.location) = lower(:location))
            order by i.title, i.id
            """)
    List<Internship> searchInternships(@Param("keyword") String keyword,
                                      @Param("location") String location);

    @Query("select distinct i.location from Internship i order by i.location")
    List<String> findLocations();

    List<Internship> findByRecruiterIdOrderByIdDesc(Long recruiterId);
}
