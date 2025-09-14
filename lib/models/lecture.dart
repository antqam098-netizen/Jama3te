class Lecture {
  String id;
  String title;
  String type; // "نظري" أو "عملي"
  String professor; // اختياري
  int day; // 1=Monday .. 7=Sunday
  String time; // "HH:mm" مثل "10:20"
  String location;

  Lecture({required this.id, required this.title, required this.type, this.professor = '', required this.day, required this.time, required this.location});

  Map<String, dynamic> toJson() => {
        'id': id,
        'title': title,
        'type': type,
        'professor': professor,
        'day': day,
        'time': time,
        'location': location,
      };

  static Lecture fromJson(Map<String, dynamic> m) {
    return Lecture(
      id: m['id'],
      title: m['title'],
      type: m['type'],
      professor: m['professor'] ?? '',
      day: m['day'],
      time: m['time'],
      location: m['location'],
    );
  }
}
