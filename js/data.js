const EXERCISES = [
  {
    id: "swimming", name: "Swimming", category: "Aerobic",
    muscles: ["Abs", "Back", "Shoulders", "Biceps", "Triceps", "Cardio"],
    description: "A full-body, low-impact workout that builds endurance and upper-body strength.",
    met: { HIGH: 10.0, MEDIUM: 8.3, LOW: 6.0 }
  },
  {
    id: "cycling", name: "Cycling", category: "Aerobic",
    muscles: ["Glutes", "Cardio", "Legs"],
    description: "Build cardiovascular capacity and leg strength with a controlled, repeatable rhythm.",
    met: { HIGH: 14.0, MEDIUM: 8.5, LOW: 4.0 }
  },
  {
    id: "weightlifting", name: "Weight lifting", category: "Anaerobic",
    muscles: ["Shoulders", "Legs", "Arms", "Triceps"],
    description: "Develop strength and muscle control through structured resistance movements.",
    met: { HIGH: 6.0, MEDIUM: 5.0, LOW: 3.5 }
  },
  {
    id: "plyometrics", name: "Plyometrics", category: "Anaerobic",
    muscles: ["Abs", "Legs", "Glutes"],
    description: "Explosive exercises focused on power, balance, and fast muscle activation.",
    met: { HIGH: 7.4, MEDIUM: 4.8, LOW: 2.5 }
  },
  {
    id: "yoga", name: "Yoga", category: "Flexibility",
    muscles: ["Triceps", "Biceps"],
    description: "Improve mobility, controlled strength, and breathing through intentional poses.",
    met: { HIGH: 4.0, MEDIUM: 3.0, LOW: 2.0 }
  },
  {
    id: "taichi", name: "Tai Chi", category: "Flexibility",
    muscles: ["Arms", "Legs"],
    description: "A slow, balanced practice combining continuous movement with posture and focus.",
    met: { HIGH: 5.0, MEDIUM: 3.0, LOW: 1.5 }
  },
  {
    id: "squats", name: "Squats", category: "Endurance",
    muscles: ["Glutes", "Abs", "Back"],
    description: "A fundamental lower-body movement that develops stability and functional endurance.",
    met: { HIGH: 7.0, MEDIUM: 5.0, LOW: 2.5 }
  },
  {
    id: "pullups", name: "Pull-ups", category: "Endurance",
    muscles: ["Biceps", "Arms"],
    description: "A compound upper-body exercise emphasizing back and arm strength.",
    met: { HIGH: 7.5, MEDIUM: 6.0, LOW: 4.8 }
  }
];
