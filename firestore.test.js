const { test, describe, before, after, beforeEach } = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds
} = require('@firebase/rules-unit-testing');

const PROJECT_ID = 'gen-lang-client-0254030614';

let testEnv;

function validTimestamp() {
  return new Date(Date.now() - 1000);
}

function futureTimestamp() {
  return new Date(Date.now() + 120000);
}

function validProfilePayload(userId) {
  const ts = validTimestamp();
  return {
    userId,
    displayName: 'علی رضایی',
    avatarUri: 'content://media/picker/123',
    age: 26,
    gender: 'MALE',
    heightCm: 178.0,
    weightKg: 80.5,
    activityLevel: 'ACTIVE',
    somatotype: 'MESOMORPH',
    goal: 'BULK',
    selectedThemeId: 'violet',
    createdAt: ts,
    updatedAt: ts
  };
}

function validProgramPayload(userId) {
  const ts = validTimestamp();
  return {
    userId,
    title: 'برنامه پوش پول پا',
    goalFocus: 'هایپرتروفی + FST-7',
    daysPerWeek: 4,
    days: [
      {
        dayNumber: 1,
        title: 'روز اول: سینه',
        focusSummary: 'سینه و سرشانه',
        items: [
          {
            exerciseId: 'Barbell_Bench_Press_-_Medium_Grip',
            nameFa: 'پرس سینه هالتر',
            nameEn: 'Barbell Bench Press - Medium Grip',
            muscleGroup: 'CHEST',
            difficulty: 'INTERMEDIATE',
            trainingSystem: 'PYRAMID',
            sets: 4,
            reps: '8-10',
            weightKg: 60.0,
            restSeconds: 90
          }
        ]
      }
    ],
    activeFlag: true,
    createdAt: ts,
    updatedAt: ts
  };
}

function validSessionPayload(userId) {
  const ts = validTimestamp();
  return {
    userId,
    programId: 'prog_1',
    programTitle: 'برنامه پوش پول پا',
    dayTitle: 'روز اول: سینه',
    durationSeconds: 3200,
    totalVolumeKg: 8450.5,
    totalSets: 18,
    avgHeartRate: 132,
    maxHeartRate: 164,
    caloriesBurned: 420,
    muscleSetsMap: { 'سینه': 10, 'سرشانه': 8 },
    quickNote: 'پمپ عالی روی کراس‌اور FST-7',
    pumpRating: 5,
    createdAt: ts,
    updatedAt: ts
  };
}

function validMealPayload(userId) {
  const ts = validTimestamp();
  return {
    userId,
    mealSlot: 'POST_WORKOUT',
    title: 'سینه مرغ و برنج کته',
    calories: 620,
    proteinGrams: 52,
    carbsGrams: 75,
    fatsGrams: 10,
    notes: 'بلافاصله بعد از تمرین',
    loggedDate: '2026-12-06',
    createdAt: ts,
    updatedAt: ts
  };
}

function validMetricPayload(userId) {
  const ts = validTimestamp();
  return {
    userId,
    weightKg: 80.5,
    bodyFatPercent: 14.2,
    idealWeightKg: 73.4,
    bmi: 25.4,
    somatotype: 'MESOMORPH',
    notes: 'شرایط نرمال عضلانی',
    createdAt: ts,
    updatedAt: ts
  };
}

function validCustomExercisePayload(userId) {
  const ts = validTimestamp();
  return {
    userId,
    nameFa: 'هاگ اسکوات دستگاه',
    nameEn: 'Hack Squat',
    muscleGroup: 'LEGS',
    difficulty: 'INTERMEDIATE',
    equipment: 'دستگاه هاگ',
    instructions: 'پشت چسبیده به تکیه‌گاه، کنترل کامل در بخش منفی حرکت.',
    demoImageUrl: 'https://example.com/0.jpg',
    demoSecondaryUrl: 'https://example.com/1.jpg',
    createdAt: ts,
    updatedAt: ts
  };
}

describe('RadinFit Firestore Zero-Trust Security Rules', () => {
  before(async () => {
    const [host, portStr] = (process.env.FIRESTORE_EMULATOR_HOST || '127.0.0.1:8085').split(':');
    testEnv = await initializeTestEnvironment({
      projectId: PROJECT_ID,
      firestore: {
        host,
        port: Number(portStr),
        rules: fs.readFileSync('firestore.rules', 'utf8')
      }
    });
  });

  after(async () => {
    await testEnv.cleanup();
  });

  beforeEach(async () => {
    await testEnv.clearFirestore();
  });

  test('denies unauthenticated reads and writes across all user paths', async () => {
    const unauthDb = testEnv.unauthenticatedContext().firestore();
    await assertFails(unauthDb.collection('users').doc('userA').get());
    await assertFails(unauthDb.collection('users').doc('userA').set(validProfilePayload('userA')));
    await assertFails(unauthDb.collection('users').doc('userA').collection('programs').get());
    await assertFails(unauthDb.collection('users').doc('userA').collection('sessions').add(validSessionPayload('userA')));
  });

  test('allows owner CRUD on profile, programs, sessions, meals, metrics, custom_exercises and blocks cross-user access', async () => {
    const userADb = testEnv.authenticatedContext('userA').firestore();
    const userBDb = testEnv.authenticatedContext('userB').firestore();

    // Owner creates and updates profile
    await assertSucceeds(userADb.collection('users').doc('userA').set(validProfilePayload('userA')));
    await assertSucceeds(
      userADb.collection('users').doc('userA').update({
        displayName: 'علی قهرمان',
        selectedThemeId: 'cyan',
        updatedAt: validTimestamp()
      })
    );
    await assertSucceeds(userADb.collection('users').doc('userA').get());

    // Cross-user profile read/write denied
    await assertFails(userBDb.collection('users').doc('userA').get());
    await assertFails(userBDb.collection('users').doc('userA').update({ displayName: 'hack', updatedAt: validTimestamp() }));

    // Subcollections owner create & query
    await assertSucceeds(userADb.collection('users').doc('userA').collection('programs').doc('prog1').set(validProgramPayload('userA')));
    await assertSucceeds(userADb.collection('users').doc('userA').collection('sessions').doc('sess1').set(validSessionPayload('userA')));
    await assertSucceeds(userADb.collection('users').doc('userA').collection('meals').doc('meal1').set(validMealPayload('userA')));
    await assertSucceeds(userADb.collection('users').doc('userA').collection('metrics').doc('met1').set(validMetricPayload('userA')));
    await assertSucceeds(userADb.collection('users').doc('userA').collection('custom_exercises').doc('ex1').set(validCustomExercisePayload('userA')));

    await assertSucceeds(userADb.collection('users').doc('userA').collection('programs').get());
    await assertSucceeds(userADb.collection('users').doc('userA').collection('sessions').get());

    // Partial update on program matching toUpdateMap()
    await assertSucceeds(
      userADb.collection('users').doc('userA').collection('programs').doc('prog1').update({
        title: 'برنامه ویرایش‌شده',
        goalFocus: 'قدرت',
        daysPerWeek: 3,
        days: validProgramPayload('userA').days,
        activeFlag: false,
        updatedAt: validTimestamp()
      })
    );

    // Cross-user subcollection read/write/delete denied
    await assertFails(userBDb.collection('users').doc('userA').collection('programs').get());
    await assertFails(userBDb.collection('users').doc('userA').collection('programs').doc('prog1').delete());
    await assertFails(userBDb.collection('users').doc('userA').collection('sessions').doc('sess1').set(validSessionPayload('userA')));
  });

  test('rejects future timestamps, spoofed userId, immutable field tampering, and invalid enums/ranges', async () => {
    const userADb = testEnv.authenticatedContext('userA').firestore();

    // Future timestamp rejected
    const badProfile = validProfilePayload('userA');
    badProfile.createdAt = futureTimestamp();
    await assertFails(userADb.collection('users').doc('userA').set(badProfile));

    // Spoofed userId rejected
    await assertFails(userADb.collection('users').doc('userA').collection('meals').doc('m1').set(validMealPayload('userB')));

    // Invalid daysPerWeek rejected
    const badProgram = validProgramPayload('userA');
    badProgram.daysPerWeek = 9;
    await assertFails(userADb.collection('users').doc('userA').collection('programs').doc('p1').set(badProgram));

    // Invalid mealSlot rejected
    const badMeal = validMealPayload('userA');
    badMeal.mealSlot = 'MIDNIGHT_PIZZA';
    await assertFails(userADb.collection('users').doc('userA').collection('meals').doc('m2').set(badMeal));

    // Immutable createdAt cannot change on update
    await assertSucceeds(userADb.collection('users').doc('userA').set(validProfilePayload('userA')));
    await assertFails(
      userADb.collection('users').doc('userA').update({
        createdAt: validTimestamp(),
        updatedAt: validTimestamp()
      })
    );
  });
});
