package kfupm.clinic.service;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import kfupm.clinic.api.Result;
import kfupm.clinic.ds.AVLTree;
import kfupm.clinic.ds.HashTable;
import kfupm.clinic.ds.LinkedQueue;
import kfupm.clinic.ds.LinkedStack;
import kfupm.clinic.ds.MaxHeap;
import kfupm.clinic.ds.SinglyLinkedList;
import kfupm.clinic.service.KMPMatcher;
import kfupm.clinic.service.NaiveMatcher;
import kfupm.clinic.service.StringMatcher;
import kfupm.clinic.model.Action;
import kfupm.clinic.model.ActionType;
import kfupm.clinic.model.Appointment;
import kfupm.clinic.model.AppointmentKey;
import kfupm.clinic.model.Patient;
import kfupm.clinic.model.UrgentPatient;
import kfupm.clinic.model.VisitLogEntry;

public class ClinicServiceImpl implements ClinicService {

    private final HashTable<String, Patient> patients = new HashTable<>();
    private final HashTable<String, Appointment> appointmentsById = new HashTable<>();
    private final HashTable<String, String> occupiedSlots = new HashTable<>();

    private final AVLTree<AppointmentKey, Appointment> appointmentTree = new AVLTree<>();

    private LinkedQueue<Patient> walkIns = new LinkedQueue<>();

    private final Comparator<UrgentPatient> urgentComparator =
            (a, b) -> {
                int severityCompare = Integer.compare(a.severity(), b.severity());
                if (severityCompare != 0) return severityCompare;

                // Older urgent patient has higher priority
                return Long.compare(b.arrivalEpochMillis(), a.arrivalEpochMillis());
            };

    private MaxHeap<UrgentPatient> urgentPatients = new MaxHeap<>(10000, urgentComparator);

    private SinglyLinkedList<VisitLogEntry> visitLog = new SinglyLinkedList<>();
    private final LinkedStack<Action> undoStack = new LinkedStack<>();

    private final StringMatcher naiveMatcher = new NaiveMatcher();
    private final StringMatcher kmpMatcher = new KMPMatcher();

    private int nextAppointmentNumber = 1;

    // ---------------- Patients ----------------

    @Override
    public Result<Void> addPatient(String id, String name, String phone) {
        if (id == null || id.isBlank()) {
            return Result.fail("Patient id is required.");
        }

        if (patients.get(id) != null) {
            return Result.fail("Patient already exists.");
        }

        Patient patient = new Patient(id, name, phone);
        patients.put(id, patient);

        undoStack.push(new Action(ActionType.ADD_PATIENT, patient));

        return Result.ok(null, "Patient added.");
    }

    @Override
    public Result<Patient> findPatient(String id) {
        Patient patient = patients.get(id);

        if (patient == null) {
            return Result.fail("Patient not found.");
        }

        return Result.ok(patient, "Patient found.");
    }

    @Override
    public Result<Void> deletePatient(String id) {
        Patient removed = patients.remove(id);

        if (removed == null) {
            return Result.fail("Patient not found.");
        }

        undoStack.push(new Action(ActionType.DELETE_PATIENT, removed));

        return Result.ok(null, "Patient deleted.");
    }

    // ---------------- Appointments ----------------

    @Override
    public Result<String> addAppointment(String patientId, LocalDate date, LocalTime time, String doctor) {
        Patient patient = patients.get(patientId);

        if (patient == null) {
            return Result.fail("Patient not found.");
        }

        AppointmentKey tempKey = new AppointmentKey(date, time, "");
        String slotKey = tempKey.slotKey();

        if (occupiedSlots.get(slotKey) != null) {
            return Result.fail("This appointment slot is already taken.");
        }

        String appointmentId = generateAppointmentId();

        Appointment appointment = new Appointment(
                appointmentId,
                patient.id(),
                patient.name(),
                patient.phone(),
                date,
                time,
                doctor
        );

        AppointmentKey key = new AppointmentKey(date, time, appointmentId);

        appointmentTree.put(key, appointment);
        appointmentsById.put(appointmentId, appointment);
        occupiedSlots.put(slotKey, appointmentId);

        undoStack.push(new Action(ActionType.ADD_APPT, appointment));

        return Result.ok(appointmentId, "Appointment added.");
    }

    @Override
    public Result<Void> cancelAppointment(String appointmentId) {
        Appointment appointment = appointmentsById.remove(appointmentId);

        if (appointment == null) {
            return Result.fail("Appointment not found.");
        }

        AppointmentKey key = makeKey(appointment);
        appointmentTree.remove(key);
        occupiedSlots.remove(key.slotKey());

        undoStack.push(new Action(ActionType.CANCEL_APPT, appointment));

        return Result.ok(null, "Appointment cancelled.");
    }

    @Override
    public Result<Appointment> findAppointment(String appointmentId) {
        Appointment appointment = appointmentsById.get(appointmentId);

        if (appointment == null) {
            return Result.fail("Appointment not found.");
        }

        return Result.ok(appointment, "Appointment found.");
    }

    @Override
    public List<Appointment> viewDay(LocalDate date) {
        List<Appointment> result = new ArrayList<>();

        appointmentTree.inOrder((key, appointment) -> {
            if (appointment.date().equals(date)) {
                result.add(appointment);
            }
        });

        return result;
    }

    @Override
    public List<Appointment> viewRange(LocalDate date, LocalTime start, LocalTime end) {
        List<Appointment> result = new ArrayList<>();

        appointmentTree.inOrder((key, appointment) -> {
            boolean sameDate = appointment.date().equals(date);
            boolean atOrAfterStart = !appointment.time().isBefore(start);
            boolean atOrBeforeEnd = !appointment.time().isAfter(end);

            if (sameDate && atOrAfterStart && atOrBeforeEnd) {
                result.add(appointment);
            }
        });

        return result;
    }

    // ---------------- Walk-ins ----------------

    @Override
    public Result<Void> addWalkIn(String patientId) {
        Patient patient = patients.get(patientId);

        if (patient == null) {
            return Result.fail("Patient not found.");
        }

        walkIns.enqueue(patient);
        undoStack.push(new Action(ActionType.ADD_WALKIN, patient));

        return Result.ok(null, "Walk-in added.");
    }

    @Override
    public List<Patient> viewWalkIns() {
        return walkIns.toList();
    }

    // ---------------- Urgent ----------------

    @Override
    public Result<Void> addUrgent(String patientId, int severity) {
        Patient patient = patients.get(patientId);

        if (patient == null) {
            return Result.fail("Patient not found.");
        }

        if (severity < 1) {
            return Result.fail("Severity must be positive.");
        }

        UrgentPatient urgent = new UrgentPatient(
                patient,
                severity,
                System.currentTimeMillis()
        );

        urgentPatients.push(urgent);
        undoStack.push(new Action(ActionType.ADD_URGENT, urgent));

        return Result.ok(null, "Urgent patient added.");
    }

    @Override
    public Result<UrgentPatient> peekUrgent() {
        UrgentPatient urgent = urgentPatients.peek();

        if (urgent == null) {
            return Result.fail("No urgent patients.");
        }

        return Result.ok(urgent, "Top urgent patient.");
    }

    @Override
    public List<UrgentPatient> viewUrgentsSnapshot() {
        return urgentPatients.toListSnapshot();
    }

    // ---------------- Serve + Log ----------------

    @Override
    public Result<VisitLogEntry> serveNext(String doctor, String note) {
        Patient servedPatient;
        String type;
        Object servedPayload;

        if (!urgentPatients.isEmpty()) {
            UrgentPatient urgent = urgentPatients.pop();
            servedPatient = urgent.patient();
            type = "URGENT";
            servedPayload = urgent;
        } else if (!walkIns.isEmpty()) {
            Patient walkIn = walkIns.dequeue();
            servedPatient = walkIn;
            type = "WALKIN";
            servedPayload = walkIn;
        } else {
            AVLTree.Entry<AppointmentKey, Appointment> min =
                    appointmentTree.minEntry();

            if (min == null) {
                return Result.fail("No patients waiting.");
            }

            Appointment appointment = min.value();

            appointmentTree.remove(min.key());
            appointmentsById.remove(appointment.appointmentId());
            occupiedSlots.remove(min.key().slotKey());

            servedPatient = patients.get(appointment.patientId());

            if (servedPatient == null) {
                servedPatient = new Patient(
                        appointment.patientId(),
                        appointment.patientName(),
                        appointment.phone()
                );
            }

            type = "APPOINTMENT";
            servedPayload = appointment;
        }

        VisitLogEntry entry = new VisitLogEntry(
                System.currentTimeMillis(),
                servedPatient.id(),
                servedPatient.name(),
                type,
                doctor,
                note
        );

        visitLog.addLast(entry);

        undoStack.push(new Action(
                ActionType.SERVE,
                new ServeUndoData(type, servedPayload, entry)
        ));

        return Result.ok(entry, "Patient served.");
    }

    @Override
    public List<VisitLogEntry> printLog() {
        return visitLog.toList();
    }

    // ---------------- Search ----------------

    @Override
    public List<VisitLogEntry> searchLogNaive(String pattern) {
        List<VisitLogEntry> result = new ArrayList<>();

        for (VisitLogEntry entry : visitLog.toList()) {
            if (naiveMatcher.contains(entry.notes(), pattern)) {
                result.add(entry);
            }
        }

        return result;
    }

    @Override
    public List<VisitLogEntry> searchLogKmp(String pattern) {
        List<VisitLogEntry> result = new ArrayList<>();

        for (VisitLogEntry entry : visitLog.toList()) {
            if (kmpMatcher.contains(entry.notes(), pattern)) {
                result.add(entry);
            }
        }

        return result;
    }

    // ---------------- Undo ----------------

    @Override
    public Result<Action> undo() {
        Action action = undoStack.pop();

        if (action == null) {
            return Result.fail("Nothing to undo.");
        }

        switch (action.type()) {
            case ADD_PATIENT -> {
                Patient patient = (Patient) action.payload();
                patients.remove(patient.id());
            }

            case DELETE_PATIENT -> {
                Patient patient = (Patient) action.payload();
                patients.put(patient.id(), patient);
            }

            case ADD_APPT -> {
                Appointment appointment = (Appointment) action.payload();
                AppointmentKey key = makeKey(appointment);

                appointmentTree.remove(key);
                appointmentsById.remove(appointment.appointmentId());
                occupiedSlots.remove(key.slotKey());
            }

            case CANCEL_APPT -> {
                Appointment appointment = (Appointment) action.payload();
                AppointmentKey key = makeKey(appointment);

                appointmentTree.put(key, appointment);
                appointmentsById.put(appointment.appointmentId(), appointment);
                occupiedSlots.put(key.slotKey(), appointment.appointmentId());
            }

            case ADD_WALKIN -> {
                Patient patient = (Patient) action.payload();
                removeLastWalkIn(patient.id());
            }

            case ADD_URGENT -> {
                UrgentPatient urgent = (UrgentPatient) action.payload();
                removeUrgent(urgent);
            }

            case SERVE -> {
                ServeUndoData data = (ServeUndoData) action.payload();

                removeLogEntry(data.logEntry());

                if (data.type().equals("URGENT")) {
                    urgentPatients.push((UrgentPatient) data.payload());
                } else if (data.type().equals("WALKIN")) {
                    putWalkInAtFront((Patient) data.payload());
                } else if (data.type().equals("APPOINTMENT")) {
                    Appointment appointment = (Appointment) data.payload();
                    AppointmentKey key = makeKey(appointment);

                    appointmentTree.put(key, appointment);
                    appointmentsById.put(appointment.appointmentId(), appointment);
                    occupiedSlots.put(key.slotKey(), appointment.appointmentId());
                }
            }
        }

        return Result.ok(action, "Undo completed.");
    }

    // ---------------- Helpers ----------------

    private String generateAppointmentId() {
        return "A" + nextAppointmentNumber++;
    }

    private AppointmentKey makeKey(Appointment appointment) {
        return new AppointmentKey(
                appointment.date(),
                appointment.time(),
                appointment.appointmentId()
        );
    }

    private void removeLastWalkIn(String patientId) {
        List<Patient> list = walkIns.toList();

        int removeIndex = -1;

        for (int i = list.size() - 1; i >= 0; i--) {
            if (list.get(i).id().equals(patientId)) {
                removeIndex = i;
                break;
            }
        }

        LinkedQueue<Patient> rebuilt = new LinkedQueue<>();

        for (int i = 0; i < list.size(); i++) {
            if (i != removeIndex) {
                rebuilt.enqueue(list.get(i));
            }
        }

        walkIns = rebuilt;
    }

    private void putWalkInAtFront(Patient patient) {
        List<Patient> oldList = walkIns.toList();

        LinkedQueue<Patient> rebuilt = new LinkedQueue<>();
        rebuilt.enqueue(patient);

        for (Patient p : oldList) {
            rebuilt.enqueue(p);
        }

        walkIns = rebuilt;
    }

    private void removeUrgent(UrgentPatient target) {
        List<UrgentPatient> list = urgentPatients.toListSnapshot();

        MaxHeap<UrgentPatient> rebuilt = new MaxHeap<>(10000, urgentComparator);

        boolean removed = false;

        for (UrgentPatient urgent : list) {
            boolean samePatient = urgent.patient().id().equals(target.patient().id());
            boolean sameSeverity = urgent.severity() == target.severity();
            boolean sameArrival = urgent.arrivalEpochMillis() == target.arrivalEpochMillis();

            if (!removed && samePatient && sameSeverity && sameArrival) {
                removed = true;
            } else {
                rebuilt.push(urgent);
            }
        }

        urgentPatients = rebuilt;
    }

    private void removeLogEntry(VisitLogEntry target) {
        List<VisitLogEntry> list = visitLog.toList();

        SinglyLinkedList<VisitLogEntry> rebuilt = new SinglyLinkedList<>();

        boolean removed = false;

        for (VisitLogEntry entry : list) {
            if (!removed && entry.equals(target)) {
                removed = true;
            } else {
                rebuilt.addLast(entry);
            }
        }

        visitLog = rebuilt;
    }

    private record ServeUndoData(String type, Object payload, VisitLogEntry logEntry) {
    }
}