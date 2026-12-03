from django.db import transaction

from .models import RiderAssignment, RiderAssignmentHistory


@transaction.atomic
def assign_rider(*, order, rider_name, rider_phone, actor):
    assignment, _ = RiderAssignment.objects.select_for_update().get_or_create(
        order=order,
        defaults={"rider_name": rider_name, "rider_phone": rider_phone, "assigned_by": actor},
    )
    if assignment.pk and (assignment.rider_name != rider_name or assignment.rider_phone != rider_phone):
        assignment.rider_name = rider_name
        assignment.rider_phone = rider_phone
        assignment.assigned_by = actor
        assignment.save(update_fields=("rider_name", "rider_phone", "assigned_by", "assigned_at", "updated_at"))
    elif assignment.assigned_by_id != actor.pk:
        assignment.assigned_by = actor
        assignment.save(update_fields=("assigned_by", "assigned_at", "updated_at"))

    RiderAssignmentHistory.objects.create(
        order=order,
        rider_name=rider_name,
        rider_phone=rider_phone,
        actor=actor,
    )
    return assignment
