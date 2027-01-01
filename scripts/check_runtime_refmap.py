#!/usr/bin/env python3
"""Validate the real produced runtime refmap before the canonical copy is allowed."""
import json
from pathlib import Path
import sys
import zipfile

REFMAP = 'nutrition_and_metabolism.refmap.json'
CONFIG = 'nutrition_and_metabolism.mixins.json'
PREFIX = 'com/goodcontent/nutritionandmetabolism/mixin/'
LIVING = 'Lnet/minecraft/world/entity/LivingEntity;'
LEVEL = 'Lnet/minecraft/world/level/Level;'
STACK = 'Lnet/minecraft/world/item/ItemStack;'
EFFECT = 'Lnet/minecraft/world/effect/MobEffectInstance;'
FOOD = 'Lnet/minecraft/world/food/FoodData;'
RULES = 'Lnet/minecraft/world/level/GameRules;'
KEY = '(Lnet/minecraft/world/level/GameRules$Key;)Z'
MOB_EFFECT = 'Lnet/minecraft/world/effect/MobEffect;'
ENTITY = 'Lnet/minecraft/world/entity/Entity;'
REQUIRED = {
    'PaidRecoveryMixin': {'tick': FOOD + 'm_38710_(Lnet/minecraft/world/entity/player/Player;)V',
                          RULES + 'getBoolean' + KEY: RULES + 'm_46207_' + KEY},
    'RecoveryEffectMixin': {'applyEffectTick': MOB_EFFECT + f'm_6742_({LIVING}I)V',
                            'applyInstantenousEffect': MOB_EFFECT + f'm_19461_({ENTITY}{ENTITY}{LIVING}ID)V',
                            LIVING + 'heal(F)V': LIVING + 'm_5634_(F)V'},
    'MobEffectInstanceAccessor': {'duration': 'f_19503_:I', 'amplifier': 'f_19504_:I'},
    'PlayerExhaustionMixin': {'causeFoodExhaustion': 'Lnet/minecraft/world/entity/player/Player;m_36399_(F)V',
                              FOOD + 'addExhaustion(F)V': FOOD + 'm_38703_(F)V'},
    'FruitFoodEffectMixin': {'addEatEffect': LIVING + f'm_21063_({STACK}{LEVEL}{LIVING})V',
                              LIVING + f'addEffect({EFFECT})Z': LIVING + f'm_7292_({EFFECT})Z'},
    'NativeLunchBagFinishMixin': {STACK + f'finishUsingItem({LEVEL}{LIVING}){STACK}': STACK + f'm_41671_({LEVEL}{LIVING}){STACK}'},
}


def validate(archive, compiled):
    with zipfile.ZipFile(archive) as jar:
        for entry in [REFMAP, CONFIG]:
            if jar.namelist().count(entry) != 1:
                raise ValueError(f'Runtime archive must contain exactly one {entry}')
        if json.loads(jar.read(CONFIG)).get('refmap') != REFMAP:
            raise ValueError('Runtime mixin config points to a different refmap')
        runtime = jar.read(REFMAP)
        if runtime != compiled:
            raise ValueError('Runtime refmap is not the freshly compiled one')
    table = json.loads(runtime)
    mappings = table.get('mappings')
    if not mappings or mappings != table.get('data', {}).get('searge'):
        raise ValueError('Missing/mismatched default and production mappings')
    for mixin, selectors in REQUIRED.items():
        entries = mappings.get(PREFIX + mixin, {})
        if not all(entries.get(key) == value for key, value in selectors.items()):
            raise ValueError(f'Missing runtime mappings for {mixin}: {selectors}')


if __name__ == '__main__':
    artifact, generated_refmap = map(Path, sys.argv[1:])
    validate(artifact, generated_refmap.read_bytes())
