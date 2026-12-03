"""Local development settings."""

# Settings modules intentionally re-export shared values.
# ruff: noqa: F401, F403, F405

from .base import *  # noqa: F401,F403

DEBUG = env("DEBUG", default=True)
ALLOWED_HOSTS = [*ALLOWED_HOSTS, "testserver"]
