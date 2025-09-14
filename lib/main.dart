import 'dart:convert';
import 'package:flutter/material.dart';
import 'package:shared_preferences/shared_preferences.dart';
import 'models/lecture.dart';
import 'package:uuid/uuid.dart';
import 'package:flutter/services.dart';
import 'package:intl/intl.dart';

void main() async {
  WidgetsFlutterBinding.ensureInitialized();
  runApp(MyApp());
}

class MyApp extends StatelessWidget {
  @override
  Widget build(BuildContext context) {
    return MaterialApp(
      title: 'جامعتي',
      theme: ThemeData(
        primarySwatch: Colors.indigo,
      ),
      home: HomePage(),
      debugShowCheckedModeBanner: false,
    );
  }
}

class HomePage extends StatefulWidget {
  @override
  _HomePageState createState() => _HomePageState();
}

class _HomePageState extends State<HomePage> {
  final MethodChannel _channel = MethodChannel('com.abdullah.jamia/notifications');
  List<Lecture> lectures = [];
  String quickSearch = '';
  TimeOfDay dailyReminderTime = TimeOfDay(hour: 6, minute: 0);

  @override
  void initState() {
    super.initState();
    loadData();
  }

  Future<void> loadData() async {
    final prefs = await SharedPreferences.getInstance();
    final s = prefs.getString('lectures');
    if (s != null && s.isNotEmpty) {
      final arr = jsonDecode(s) as List;
      lectures = arr.map((e) => Lecture.fromJson(Map<String, dynamic>.from(e))).toList();
    }
    final dr = prefs.getString('daily_reminder');
    if (dr != null) {
      final parts = dr.split(':');
      dailyReminderTime = TimeOfDay(hour: int.parse(parts[0]), minute: int.parse(parts[1]));
    }
    setState(() {});
  }

  Future<void> saveData() async {
    final prefs = await SharedPreferences.getInstance();
    final s = jsonEncode(lectures.map((e) => e.toJson()).toList());
    await prefs.setString('lectures', s);
    await prefs.setString('daily_reminder', '${dailyReminderTime.hour}:${dailyReminderTime.minute}');
  }

  Future<void> scheduleLectureReminder(Lecture lec) async {
    final parts = lec.time.split(':');
    final hour = int.parse(parts[0]);
    final minute = int.parse(parts[1]);
    await _channel.invokeMethod('scheduleLecture', {
      'id': lec.id,
      'day': lec.day,
      'hour': hour,
      'minute': minute,
      'title': lec.title,
      'type': lec.type,
      'professor': lec.professor,
      'location': lec.location,
    });
  }

  Future<void> cancelLectureReminder(String id) async {
    await _channel.invokeMethod('cancelLecture', {'id': id});
  }

  Future<void> scheduleDailySummary() async {
    await _channel.invokeMethod('scheduleDailySummary', {
      'hour': dailyReminderTime.hour,
      'minute': dailyReminderTime.minute,
    });
  }

  Future<void> cancelDailySummary() async {
    await _channel.invokeMethod('cancelDailySummary');
  }

  void addLecture(Lecture lec) async {
    lectures.add(lec);
    await saveData();
    await scheduleLectureReminder(lec);
    setState(() {});
  }

  void deleteLecture(Lecture lec) async {
    lectures.removeWhere((e) => e.id == lec.id);
    await saveData();
    await cancelLectureReminder(lec.id);
    setState(() {});
  }

  List<Lecture> filtered() {
    if (quickSearch.trim().isEmpty) return lectures;
    final q = quickSearch.toLowerCase();
    return lectures.where((l) => l.title.toLowerCase().contains(q) || l.professor.toLowerCase().contains(q) || l.location.toLowerCase().contains(q)).toList();
  }

  Future<void> pickDailyReminderTime() async {
    final t = await showTimePicker(context: context, initialTime: dailyReminderTime);
    if (t != null) {
      dailyReminderTime = t;
      await saveData();
      await cancelDailySummary();
      await scheduleDailySummary();
      setState(() {});
    }
  }

  Widget buildLectureCard(Lecture l) {
    return Card(
      child: ListTile(
        title: Text('${l.title} (${l.type})'),
        subtitle: Text('${l.time}  — ${l.location}  \n${l.professor}'),
        trailing: IconButton(icon: Icon(Icons.delete), onPressed: () => deleteLecture(l)),
      ),
    );
  }

  Future<void> openAddDialog() async {
    final _formKey = GlobalKey<FormState>();
    final titleC = TextEditingController();
    final profC = TextEditingController();
    final locC = TextEditingController();
    String type = 'نظري';
    int day = DateTime.monday;
    TimeOfDay t = TimeOfDay(hour: 10, minute: 0);
    await showDialog(
      context: context,
      builder: (ctx) {
        return StatefulBuilder(builder: (ctx, setS) {
          return AlertDialog(
            title: Text('أضف محاضرة'),
            content: SingleChildScrollView(
              child: Form(
                key: _formKey,
                child: Column(
                  children: [
                    TextFormField(controller: titleC, decoration: InputDecoration(labelText: 'اسم المحاضرة'), validator: (v)=> v==null||v.isEmpty? 'مطلوب':null),
                    DropdownButtonFormField<String>(value: type, items: ['نظري','عملي'].map((e)=>DropdownMenuItem(value:e,child:Text(e))).toList(), onChanged:(v){ if(v!=null) setS(()=> type=v); }),
                    TextFormField(controller: profC, decoration: InputDecoration(labelText: 'اسم الدكتور (اختياري)')),
                    TextFormField(controller: locC, decoration: InputDecoration(labelText: 'المكان')),
                    SizedBox(height:8),
                    DropdownButtonFormField<int>(value: day, items: [DateTime.monday,DateTime.tuesday,DateTime.wednesday,DateTime.thursday,DateTime.friday,DateTime.saturday,DateTime.sunday].map((d)=>DropdownMenuItem(value:d,child:Text(DateFormat.E().format(DateTime(2020,1,d))))).toList(), onChanged:(v){ if(v!=null) setS(()=> day=v); }),
                    SizedBox(height:8),
                    Row(children:[Text('الوقت: ${t.format(context)}'), Spacer(), TextButton(onPressed: () async { final nt = await showTimePicker(context: context, initialTime: t); if (nt!=null) { setS(()=> t=nt); } }, child: Text('اختيار'))]),
                  ],
                ),
              ),
            ),
            actions: [
              TextButton(onPressed: ()=>Navigator.pop(ctx), child: Text('إلغاء')),
              ElevatedButton(onPressed: () async {
                if(_formKey.currentState!.validate()){
                  final id = Uuid().v4();
                  final lec = Lecture(id: id, title: titleC.text, type: type, professor: profC.text, day: day, time: '${t.hour.toString().padLeft(2,'0')}:${t.minute.toString().padLeft(2,'0')}', location: locC.text);
                  addLecture(lec);
                  Navigator.pop(ctx);
                }
              }, child: Text('حفظ')),
            ],
          );
        });
      }
    );
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(
        title: Text('جامعتي'),
        actions: [
          IconButton(icon: Icon(Icons.search), onPressed: () async { final q = await showSearch(context: context, delegate: QuickSearchDelegate(lectures)); if (q!=null) setState(() => quickSearch=q); }),
          PopupMenuButton(
            itemBuilder: (c)=> [
              PopupMenuItem(child: Text('ضبط إشعار يومي'), value: 'daily'),
              PopupMenuItem(child: Text('حول'), value: 'about'),
            ], onSelected: (v) async { if(v=='daily') await pickDailyReminderTime(); else if(v=='about') showAboutDialog(context: context, applicationName: 'جامعتي', children:[Text('تم إنشاء هذا المشروع بواسطة ABDULLAH ALASAAD & ARX-Tech')]); }
          )
        ],
      ),
      body: Padding(
        padding: const EdgeInsets.all(8.0),
        child: Column(
          children: [
            TextField(decoration: InputDecoration(labelText: 'بحث سريع (Quick Search)', prefixIcon: Icon(Icons.search)), onChanged: (v)=>setState(()=>quickSearch=v)),
            SizedBox(height:8),
            Expanded(
              child: ListView(
                children: filtered().map((l) => buildLectureCard(l)).toList(),
              ),
            ),
            SizedBox(height:8),
            ListTile(
              title: Text('تابعنا على الفيسبوك'),
              subtitle: Text('https://www.facebook.com/profile.php?id=61579097697055'),
              leading: Icon(Icons.facebook),
              onTap: (){},
            ),
            ListTile(
              title: Text('تواصل مع فريق الدعم'),
              subtitle: Text('https://t.me/mar01abdullah'),
              leading: Icon(Icons.send),
              onTap: (){},
            ),
            SizedBox(height:8),
            Text('تم إنشاء هذا المشروع بواسطة ABDULLAH ALASAAD & ARX-Tech', textAlign: TextAlign.center),
          ],
        ),
      ),
      floatingActionButton: FloatingActionButton(onPressed: openAddDialog, child: Icon(Icons.add)),
    );
  }
}

class QuickSearchDelegate extends SearchDelegate<String?> {
  final List<Lecture> data;
  QuickSearchDelegate(this.data);

  @override
  List<Widget>? buildActions(BuildContext context) { return [IconButton(icon: Icon(Icons.clear), onPressed: () => query = '')]; }
  @override
  Widget? buildLeading(BuildContext context) { return IconButton(icon: Icon(Icons.arrow_back), onPressed: () => close(context, null)); }

  @override
  Widget buildResults(BuildContext context) { return buildSuggestions(context); }

  @override
  Widget buildSuggestions(BuildContext context) {
    final q = query.toLowerCase();
    final list = data.where((l) => l.title.toLowerCase().contains(q) || l.professor.toLowerCase().contains(q) || l.location.toLowerCase().contains(q)).toList();
    return ListView.builder(itemCount: list.length, itemBuilder: (c,i){ final l = list[i]; return ListTile(title: Text(l.title), subtitle: Text('${l.time} - ${l.location}'), onTap: () => close(context, l.id)); });
  }
}
