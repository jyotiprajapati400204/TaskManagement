package com.example.hospital.service;

import com.example.hospital.dto.AppointmentsDto;
import com.example.hospital.entity.Appointment;
import com.example.hospital.entity.Doctors;
import com.example.hospital.entity.PatientsManagement;
import com.example.hospital.entity.User;
import com.example.hospital.exception.ResourceNotFoundException;
import com.example.hospital.exception.SlotAlreadyBookedException;
import com.example.hospital.mapper.MapperDTO;
import com.example.hospital.repository.AppointmentRepository;
import com.example.hospital.repository.DoctorsRepository;
import com.example.hospital.repository.PatientsRepository;
import com.example.hospital.repository.UserRepo;
import java.sql.Time;
import java.util.Date;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public final class AppointmentSerivce {  

    @Autowired
    private UserRepo userRepo;

    @Autowired
    private DoctorsService DocService;
    @Autowired
    private PatientService patientService;
    @Autowired
    private PatientsRepository patientRepo;
    @Autowired
    private AppointmentRepository appointmentrepo;
    @Autowired
    private DoctorsRepository doctorRepo;

    public List<AppointmentsDto> getAppointmentsByDoctor(Long doctorId) {

        User doctor = userRepo.findById(doctorId)
                .orElseThrow(() -> new ResourceNotFoundException("Doctor not found"));

        return appointmentrepo.findByDoctorId(doctorId)
                .stream()
                .map(MapperDTO::toDTO)
                .collect(Collectors.toList());
    }

    public List<AppointmentsDto> getAllAppointments() {
        return appointmentrepo.findAll()
                .stream()
                .map(MapperDTO::toDTO)
                .collect(java.util.stream.Collectors.toList());
    }

    public AppointmentsDto getAppointmentById(Long id) {
        Appointment appointment = appointmentrepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment not found"));

        return MapperDTO.toDTO(appointment);
    }

    public Appointment saveAppointment(Appointment appointment) {
        return appointmentrepo.save(appointment);
    }

    public void deleteAllAppointment() {
        appointmentrepo.deleteAll();
    }

    public void deleteAppointmentById(Long id) {
        appointmentrepo.deleteById(id);
    }

    // NEW METHOD (DTO based)
    public AppointmentsDto createAppointment(AppointmentsDto dto) {

        User patient = userRepo.findById(dto.getPatientId())
                .orElseThrow(() -> new ResourceNotFoundException("Patient not found"));

        User doctor = userRepo.findById(dto.getDoctorId())
                .orElseThrow(() -> new ResourceNotFoundException("Doctor not found"));
        if (appointmentrepo.existsByDoctorIdAndDateAndTime(doctor.getId(), dto.getDate(), dto.getTime())) {
            throw new RuntimeException("Slot already booked");
        }
        Appointment appointment = new Appointment();
        appointment.setPatientName(dto.getPatientName());
        appointment.setDoctorName(dto.getDoctorName());
        appointment.setDate(dto.getDate());
        appointment.setTime(dto.getTime());
        appointment.setStatus(dto.getStatus());
        Appointment saved = appointmentrepo.save(appointment);

        return MapperDTO.toDTO(saved);
    }

    public AppointmentsDto updateAppointment(Long id, AppointmentsDto dto) {

        Appointment appointment = appointmentrepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment not found"));

        User patient = userRepo.findById(dto.getPatientId())
                .orElseThrow(() -> new ResourceNotFoundException("Patient not found"));

        User doctor = userRepo.findById(dto.getDoctorId())
                .orElseThrow(() -> new ResourceNotFoundException("Doctor not found"));

        if (appointmentrepo.existsByDoctorIdAndDateAndTime(doctor.getId(), dto.getDate(), dto.getTime())
                && !(appointment.getDate().equals(dto.getDate())
                && appointment.getTime().equals(dto.getTime())
                && appointment.getDoctorName().equals(doctor.getId()))) {

            throw new SlotAlreadyBookedException("Slot already booked");
        }

        appointment.setPatientName(dto.getPatientName()); 
        appointment.setDoctorName(dto.getDoctorName());
        appointment.setDate(dto.getDate());
        appointment.setTime(dto.getTime());
        appointment.setStatus((dto.getStatus()));

        Appointment updated = appointmentrepo.save(appointment);

        return MapperDTO.toDTO(updated);
    }

    public List<AppointmentsDto> getAppointmentslist() {

        return appointmentrepo.findAll()
                .stream()
                .map(MapperDTO::toDTO)
                .collect(Collectors.toList());
    }

    public List<AppointmentsDto> getAppointmentsByDoctorAndDate(Long doctorId, Date date) {

        User doctor = userRepo.findById(doctorId)
                .orElseThrow(() -> new ResourceNotFoundException("Doctor not found"));

        return appointmentrepo.findByDoctorIdAndDate(doctor.getId(), date)
                .stream()
                .map(MapperDTO::toDTO)
                .collect(Collectors.toList());
    }

    public List<AppointmentsDto> filterAppointments(Long doctorId, String status, Date date) {

        User doctor = null;
        if (doctorId != null) {
            doctor = userRepo.findById(doctorId)
                    .orElseThrow(() -> new ResourceNotFoundException("Doctor not found"));
        }

        String statusEnum = null;
        if (status != null) {
            statusEnum = String.valueOf(status.toUpperCase());
        }

        List<Appointment> appointments;

        if (doctor != null && date != null && statusEnum != null) {
            appointments = appointmentrepo.findByDoctorIdAndDateAndStatus(doctor.getId(), date, statusEnum);
        } else if (doctor != null && date != null) {
            appointments = appointmentrepo.findByDoctorIdAndDate(doctor.getId(), date);
        } else {
            appointments = appointmentrepo.findAll();
        }

        return appointments.stream()
                .map(MapperDTO::toDTO)
                .collect(Collectors.toList());
    }

    public boolean bookAppointment(Long doctorId,
            Long patientId,
            Date date,
            Time time) {

        Doctors doctor = DocService.getById(doctorId);
        Optional<PatientsManagement> patient = patientRepo.findById(patientId);
        System.out.println("doctor:" + doctor);
        System.out.println("patient:" + patient);

        if (doctor == null || patient == null) {
            return false;
        }

        // check slot
        if (appointmentrepo.existsByDoctorIdAndDateAndTime(doctor.getId(), date, time)) {
            return false;
        }

        Appointment a = new Appointment();
        a.setDoctorName(doctor.getName());
        a.setPatientName(patient.get().getName());
        a.setDoctorId(doctorId);
        a.setPatientId(patientId);
        a.setDate(date);
        a.setTime(time);
        a.setStatus("BOOKED");
//        a.setDoctorName(doctor.getName());
//        a.setPatientName(patient.getName());
        System.out.println("Appointment" + a);
        appointmentrepo.save(a);

        return true;
    }
}
