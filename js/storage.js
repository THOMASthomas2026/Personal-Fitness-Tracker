const FitnessStorage = {
  key: "stride-fitness-v1",

  defaultState() {
    return {
      profile: {
        name: "",
        age: null,
        gender: "MALE",
        height: null,
        weight: null,
        isSample: true
      },
      daily: [],
      weekly: {
        Monday: [], Tuesday: [], Wednesday: [], Thursday: [],
        Friday: [], Saturday: [], Sunday: []
      },
      weeklyTarget: 3500,
      calorieTarget: 500
    };
  },

  load() {
    try {
      const saved = JSON.parse(localStorage.getItem(this.key));
      if (!saved) return this.defaultState();
      const defaults = this.defaultState();
      return {
        ...defaults,
        ...saved,
        profile: { ...defaults.profile, ...(saved.profile || {}) },
        weekly: { ...defaults.weekly, ...(saved.weekly || {}) }
      };
    } catch (error) {
      console.warn("Saved data could not be loaded.", error);
      return this.defaultState();
    }
  },

  save(state) {
    localStorage.setItem(this.key, JSON.stringify(state));
  }
};
