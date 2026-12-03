package com.examease.service;

import com.examease.dto.ExamDtos.ExamRequest;
import com.examease.dto.ExamDtos.ExamResponse;
import com.examease.entity.Exam;
import com.examease.entity.Subject;
import com.examease.entity.User;
import com.examease.exception.ApiException;
import com.examease.repository.ExamRepository;
import com.examease.security.CurrentUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

@Service
public class ExamService {

    private final ExamRepository examRepository;
    private final SubjectService subjectService;
    private final CurrentUser currentUser;
    private final DtoMapper mapper;

    public ExamService(ExamRepository examRepository, SubjectService subjectService,
                       CurrentUser currentUser, DtoMapper mapper) {
        this.examRepository = examRepository;
        this.subjectService = subjectService;
        this.currentUser = currentUser;
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public List<ExamResponse> list(boolean upcomingOnly) {
        User user = currentUser.get();
        LocalDate today = LocalDate.now();
        List<Exam> exams = upcomingOnly
                ? examRepository.findBySubjectUserIdAndExamDateGreaterThanEqualOrderByExamDateAscStartTimeAsc(
                        user.getId(), today)
                : examRepository.findBySubjectUserIdOrderByExamDateAscStartTimeAsc(user.getId());
        return exams.stream().map(e -> mapper.toExam(e, today)).toList();
    }

    @Transactional
    public ExamResponse create(ExamRequest request) {
        User user = currentUser.get();
        Subject subject = subjectService.owned(request.subjectId(), user.getId());
        validateTimes(request);

        if (examRepository.findBySubjectId(subject.getId()).isPresent()) {
            throw ApiException.conflict("This subject already has an exam. Edit the existing exam instead.");
        }

        Exam exam = new Exam();
        exam.setSubject(subject);
        apply(exam, request);
        exam = examRepository.save(exam);
        return mapper.toExam(exam, LocalDate.now());
    }

    @Transactional
    public ExamResponse update(Long id, ExamRequest request) {
        User user = currentUser.get();
        Exam exam = examRepository.findByIdAndSubjectUserId(id, user.getId())
                .orElseThrow(() -> ApiException.notFound("Exam not found"));
        validateTimes(request);

        if (!Objects.equals(exam.getSubject().getId(), request.subjectId())) {
            Subject newSubject = subjectService.owned(request.subjectId(), user.getId());
            Long currentExamId = exam.getId();
            examRepository.findBySubjectId(newSubject.getId()).ifPresent(other -> {
                if (!Objects.equals(other.getId(), currentExamId)) {
                    throw ApiException.conflict("The selected subject already has an exam");
                }
            });
            exam.setSubject(newSubject);
        }

        apply(exam, request);
        exam = examRepository.save(exam);
        return mapper.toExam(exam, LocalDate.now());
    }

    @Transactional
    public void delete(Long id) {
        User user = currentUser.get();
        Exam exam = examRepository.findByIdAndSubjectUserId(id, user.getId())
                .orElseThrow(() -> ApiException.notFound("Exam not found"));
        examRepository.delete(exam);
    }

    private void apply(Exam exam, ExamRequest request) {
        exam.setExamDate(request.examDate());
        exam.setStartTime(request.startTime());
        exam.setEndTime(request.endTime());
        exam.setVenue(request.venue());
        exam.setNotes(request.notes());
    }

    private void validateTimes(ExamRequest request) {
        if (!request.endTime().isAfter(request.startTime())) {
            throw ApiException.badRequest("Exam end time must be after the start time");
        }
    }
}
