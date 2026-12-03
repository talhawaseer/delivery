from decimal import Decimal

from django.db import migrations


def seed_fees(apps, schema_editor):
    DeliveryZone = apps.get_model("deliveries", "DeliveryZone")
    DeliveryFeeRule = apps.get_model("deliveries", "DeliveryFeeRule")
    for code, name, fee in (("zone-1", "Zone 1", Decimal("100.00")), ("zone-2", "Zone 2", Decimal("150.00")), ("zone-3", "Zone 3", Decimal("200.00")), ("other", "Other", None)):
        zone = DeliveryZone.objects.create(code=code, name=name, is_active=True)
        if fee is not None:
            for category_type in ("food", "grocery"):
                DeliveryFeeRule.objects.create(zone=zone, category_type=category_type, fee=fee)


class Migration(migrations.Migration):
    dependencies = [("deliveries", "0002_deliveryzone_deliveryslot_deliveryfeerule")]
    operations = [migrations.RunPython(seed_fees, migrations.RunPython.noop)]
