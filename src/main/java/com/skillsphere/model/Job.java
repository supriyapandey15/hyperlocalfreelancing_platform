
package com.skillsphere.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

@Entity
@Table(name = "jobs")
public class Job {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "job_id")
	private Integer jobId;

	@Column(nullable = false, length = 150)
	private String title;

	@Column(nullable = false, length = 100)
	private String category;

	@Column(nullable = false, columnDefinition = "TEXT")
	private String description;

	@Column(nullable = false, length = 150)
	private String location;

	@Column(nullable = false, precision = 10, scale = 2)
	private BigDecimal budget;

	@Column(name = "posted_by", nullable = false)
	private Integer postedBy;

	@Column(nullable = false, length = 20)
	private String status = "OPEN";

	@Column(name = "created_at", insertable = false, updatable = false)
	private LocalDateTime createdAt;

	public Job() {
	}

	@PrePersist
	protected void onCreate() {
		if (status == null) {
			status = "OPEN";
		}
	}

	public Integer getJobId() {
		return jobId;
	}

	public void setJobId(Integer jobId) {
		this.jobId = jobId;
	}

	public String getTitle() {
		return title;
	}

	public void setTitle(String title) {
		this.title = title;
	}

	public String getCategory() {
		return category;
	}

	public void setCategory(String category) {
		this.category = category;
	}

	public String getDescription() {
		return description;
	}

	public void setDescription(String description) {
		this.description = description;
	}

	public String getLocation() {
		return location;
	}

	public void setLocation(String location) {
		this.location = location;
	}

	public BigDecimal getBudget() {
		return budget;
	}

	public void setBudget(BigDecimal budget) {
		this.budget = budget;
	}

	public Integer getPostedBy() {
		return postedBy;
	}

	public void setPostedBy(Integer postedBy) {
		this.postedBy = postedBy;
	}

	public String getStatus() {
		return status;
	}

	public void setStatus(String status) {
		this.status = status;
	}

	public LocalDateTime getCreatedAt() {
		return createdAt;
	}

	public void setCreatedAt(LocalDateTime createdAt) {
		this.createdAt = createdAt;
	}
}
