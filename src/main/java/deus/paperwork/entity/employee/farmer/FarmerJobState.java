package deus.paperwork.entity.employee.farmer;

import deus.paperwork.entity.employee.job.EmployeeJobState;

/// The mutable state of the farmer job.
///
/// The plot of the farmer is its work area, the same base zone every other
/// employee reads and the one the area sticks assign, so the farmer needs no
/// state of its own yet. It keeps its own state class because the farmer job
/// still creates one.
public class FarmerJobState extends EmployeeJobState {
}
