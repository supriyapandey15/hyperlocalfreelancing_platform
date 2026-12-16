
package com.skillsphere.model;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "job_applications", uniqueConstraints = {
		@UniqueConstraint(name = "uq_job_freelancer", columnNames = { "job_id", "freelancer_id" }) })
public class JobApplication {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "application_id")
	private Integer applicationId;

	@Column(name = "job_id", nullable = false)
	private Integer jobId;

	@Column(name = "freelancer_id", nullable = false)
	private Integer freelancerId;

	@Column(nullable = false, length = 20)
	private String status = "PENDING";

	@Column(name = "applied_at", insertable = false, updatable = false)
	private LocalDateTime appliedAt;

	public JobApplication() {
	}

	@PrePersist
	protected void onCreate() {
		if (status == null) {
			status = "PENDING";
		}
	}

	public Integer getApplicationId() {
		return applicationId;
	}

	public void setApplicationId(Integer applicationId) {
		this.applicationId = applicationId;
	}

	public Integer getJobId() {
		return jobId;
	}

	public void setJobId(Integer jobId) {
		this.jobId = jobId;
	}

	public Integer getFreelancerId() {
		return freelancerId;
	}

	public void setFreelancerId(Integer freelancerId) {
		this.freelancerId = freelancerId;
	}

	public String getStatus() {
		return status;
	}

	public void setStatus(String status) {
		this.status = status;
	}

	public LocalDateTime getAppliedAt() {
		return appliedAt;
	}

	public void setAppliedAt(LocalDateTime appliedAt) {
		this.appliedAt = appliedAt;
	}
}
