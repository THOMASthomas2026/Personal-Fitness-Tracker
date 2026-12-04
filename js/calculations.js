const FitnessCalculations = {
  bmi(weight, height) {
    if (!weight || !height) return null;
    return weight / (height * height);
  },

  bmiLabel(bmi) {
    if (bmi === null) return "Not available";
    if (bmi < 18.5) return "Below range";
    if (bmi < 25) return "In range";
    if (bmi < 30) return "Above range";
    return "High range";
  },

  bmr(profile) {
    if (!profile.age || !profile.height || !profile.weight) return null;
    const heightCm = profile.height * 100;
    if (profile.gender === "MALE") {
      return 66.47 + (13.75 * profile.weight) + (5.003 * heightCm) - (6.755 * profile.age);
    }
    return 655.1 + (9.563 * profile.weight) + (1.85 * heightCm) - (4.676 * profile.age);
  },

  calories(exercise, intensity, weight, duration) {
    if (!exercise || !weight || !duration) return 0;
    const met = exercise.met[intensity] ?? exercise.met.MEDIUM;
    return (met * weight * duration) / 60;
  },

  progress(total, target) {
    if (!target) return 0;
    return Math.min(100, Math.round((total / target) * 100));
  }
};
