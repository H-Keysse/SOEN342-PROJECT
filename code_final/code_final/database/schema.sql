CREATE TABLE Staff (
    staffID TEXT PRIMARY KEY NOT NULL,
    firstName TEXT NOT NULL,
    lastName TEXT NOT NULL,
    aID TEXT UNIQUE,
    hID TEXT UNIQUE,
    isExt INTEGER CHECK (isExt IN (0, 1)),
    type TEXT NOT NULL CHECK (type IN (
        'Administration',
        'FamilyPhysician',
        'SpecialistPhysician',
        'Nurse',
        'Other'
    ))
);

CREATE TABLE Patient (
    patientID TEXT PRIMARY KEY NOT NULL,
    firstName TEXT NOT NULL,
    lastName TEXT NOT NULL,
    birthDate TEXT NOT NULL,
    number TEXT NOT NULL
);

CREATE TABLE ClinicalLocation (
    clinicID INTEGER PRIMARY KEY,
    clinicName TEXT NOT NULL,
    address TEXT NOT NULL
);

CREATE TABLE MedicalSpecialty (
    specialtyID INTEGER PRIMARY KEY,
    name TEXT NOT NULL UNIQUE
);

CREATE TABLE Resource (
    resourceID INTEGER PRIMARY KEY,
    name TEXT NOT NULL,
    type TEXT NOT NULL
);

CREATE TABLE Schedule (
    scheduleID INTEGER PRIMARY KEY,
    availableFrom TEXT NOT NULL,
    availableTo TEXT NOT NULL,
    booked INTEGER NOT NULL DEFAULT 0
        CHECK (booked IN (0, 1)),
    professionalID TEXT NOT NULL,
    clinicID INTEGER NOT NULL,

    FOREIGN KEY (professionalID)
        REFERENCES Staff(staffID),

    FOREIGN KEY (clinicID)
        REFERENCES ClinicalLocation(clinicID),

    CHECK (availableFrom < availableTo)
);

CREATE TABLE ClinicalRecord (
    recordId TEXT PRIMARY KEY NOT NULL,
    patientID TEXT NOT NULL UNIQUE,

    FOREIGN KEY (patientID)
        REFERENCES Patient(patientID)
);

CREATE TABLE Referral (
    referralID INTEGER PRIMARY KEY,
    reason TEXT NOT NULL,
    priority INTEGER NOT NULL,
    type TEXT NOT NULL,
    status TEXT NOT NULL,
    patientID TEXT NOT NULL,
    referringProfessionalID TEXT NOT NULL,
    requestedProfessionalID TEXT,
    specialtyID INTEGER,

    FOREIGN KEY (patientID)
        REFERENCES Patient(patientID),

    FOREIGN KEY (referringProfessionalID)
        REFERENCES Staff(staffID),

    FOREIGN KEY (requestedProfessionalID)
        REFERENCES Staff(staffID),

    FOREIGN KEY (specialtyID)
        REFERENCES MedicalSpecialty(specialtyID),

    CHECK (
        requestedProfessionalID IS NOT NULL
        OR specialtyID IS NOT NULL
    )
);

CREATE TABLE Appointment (
    appointmentID INTEGER PRIMARY KEY,
    arrivalTime TEXT,
    status TEXT NOT NULL,
    startTime TEXT NOT NULL,
    endTime TEXT NOT NULL,
    additionalNotes TEXT,
    serviceName TEXT NOT NULL,
    patientID TEXT NOT NULL,
    professionalID TEXT,
    clinicID INTEGER NOT NULL,
    scheduleID INTEGER UNIQUE,
    referralID INTEGER,

    FOREIGN KEY (patientID)
        REFERENCES Patient(patientID),

    FOREIGN KEY (professionalID)
        REFERENCES Staff(staffID),

    FOREIGN KEY (clinicID)
        REFERENCES ClinicalLocation(clinicID),

    FOREIGN KEY (scheduleID)
        REFERENCES Schedule(scheduleID),

    FOREIGN KEY (referralID)
        REFERENCES Referral(referralID),

    CHECK (startTime < endTime),

    CHECK (
        status <> 'CONFIRMED'
        OR (
            scheduleID IS NOT NULL
            AND professionalID IS NOT NULL
        )
    )
);

CREATE TABLE Consultation (
    consultationID INTEGER PRIMARY KEY,
    startTime TEXT NOT NULL,
    endTime TEXT,
    observation TEXT,
    diagnosis TEXT,
    treatmentRec TEXT,
    followUpReq TEXT,
    status TEXT NOT NULL,
    appointmentID INTEGER NOT NULL UNIQUE,
    recordId TEXT NOT NULL,

    FOREIGN KEY (appointmentID)
        REFERENCES Appointment(appointmentID),

    FOREIGN KEY (recordId)
        REFERENCES ClinicalRecord(recordId),

    CHECK (
        endTime IS NULL
        OR startTime <= endTime
    )
);

CREATE TABLE WaitingListEntry (
    waitingListEntryID INTEGER PRIMARY KEY,
    priority INTEGER NOT NULL,
    requestedFrom TEXT,
    requestedTo TEXT,
    status TEXT NOT NULL,
    patientID TEXT NOT NULL,
    professionalID TEXT,
    specialtyID INTEGER,
    appointmentID INTEGER UNIQUE,

    FOREIGN KEY (patientID)
        REFERENCES Patient(patientID),

    FOREIGN KEY (professionalID)
        REFERENCES Staff(staffID),

    FOREIGN KEY (specialtyID)
        REFERENCES MedicalSpecialty(specialtyID),

    FOREIGN KEY (appointmentID)
        REFERENCES Appointment(appointmentID),

    CHECK (
        professionalID IS NOT NULL
        OR specialtyID IS NOT NULL
        OR requestedFrom IS NOT NULL
    ),

    CHECK (
        (requestedFrom IS NULL AND requestedTo IS NULL)
        OR (
            requestedFrom IS NOT NULL
            AND requestedTo IS NOT NULL
            AND requestedFrom <= requestedTo
        )
    )
);

CREATE TABLE AppointmentResource (
    appointmentID INTEGER NOT NULL,
    resourceID INTEGER NOT NULL,

    PRIMARY KEY (appointmentID, resourceID),

    FOREIGN KEY (appointmentID)
        REFERENCES Appointment(appointmentID),

    FOREIGN KEY (resourceID)
        REFERENCES Resource(resourceID)
);

CREATE TABLE ProfessionalSpecialty (
    professionalID TEXT NOT NULL,
    specialtyID INTEGER NOT NULL,

    PRIMARY KEY (professionalID, specialtyID),

    FOREIGN KEY (professionalID)
        REFERENCES Staff(staffID),

    FOREIGN KEY (specialtyID)
        REFERENCES MedicalSpecialty(specialtyID)
);

CREATE TABLE StaffClinicalLocation (
    staffID TEXT NOT NULL,
    clinicID INTEGER NOT NULL,

    PRIMARY KEY (staffID, clinicID),

    FOREIGN KEY (staffID)
        REFERENCES Staff(staffID),

    FOREIGN KEY (clinicID)
        REFERENCES ClinicalLocation(clinicID)
);
