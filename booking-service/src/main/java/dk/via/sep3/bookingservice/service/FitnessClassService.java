package dk.via.sep3.bookingservice.service;

import dk.via.sep3.bookingservice.dto.FitnessClassDTO;
import dk.via.sep3.bookingservice.dto.SaveFitnessClassDTO;

import java.time.LocalDate;
import java.util.List;

public interface FitnessClassService {
  // get a class by id (null if missing)
  FitnessClassDTO getClassById(int id);

  // get the classes between two dates (both included), also cancelled ones
  List<FitnessClassDTO> getClasses(LocalDate from, LocalDate to);

  // get the classes of one trainer
  List<FitnessClassDTO> getClassesByTrainer(int trainerId);

  // schedule a class (a trainer schedules their own classes, an admin chooses the trainer)
  FitnessClassDTO addClass(SaveFitnessClassDTO fitnessClass);

  // edit a class (a trainer only their own classes, an admin any class)
  FitnessClassDTO updateClass(int id, SaveFitnessClassDTO fitnessClass);

  // cancel a class: bookings and waiting list are removed and the booked members are notified
  FitnessClassDTO cancelClass(int id, int callerId);
}
