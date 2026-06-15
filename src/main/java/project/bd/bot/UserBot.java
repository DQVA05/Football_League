package project.bd.bot;

import java.util.HashMap;

public class UserBot {
    private long userId;
    private UserState state;
    private String user_name;
    private int numberOfTasks;

    public UserBot(long userId, String user_name) {
        this.userId = userId;
        this.user_name = user_name;
        this.state = UserState.IDLE;
        this.numberOfTasks = 0;
    }

    public long getUserId() {
        return userId;
    }

    public void setUserId(long userId) {
        this.userId = userId;
    }

    public UserState getState() {
        return state;
    }

    public void setState(UserState state) {
        this.state = state;
    }

    public String getUser_name() {
        return user_name;
    }

    public void setUser_name(String user_name) {
        this.user_name = user_name;
    }

    public int getNumberOfTasks() {
        return numberOfTasks;
    }

    public void incrementNumberOfTasks() {
        int number = getNumberOfTasks() + 1;
        setNumberOfTasks(number);
    }

    public void setNumberOfTasks(int numberOfTasks) {
        this.numberOfTasks = numberOfTasks;
    }

    // all operations to do using the class Todotask is going to be here.
    /*
     * // this code is dead but you cant use it bc it is not implemented and this
     * not project logic
     * public TodoTask searchTask(String name) {
     * TodoTask task = todoTask.get(name);
     * return task;
     * }
     * 
     * public TodoTask CreateTask(String taskName) {
     * 
     * TodoTask task = searchTask(taskName);
     * 
     * if (task == null) {
     * 
     * task = new TodoTask(taskName, null);
     * 
     * todoTask.put(taskName, task);
     * 
     * setTaskAtmoment(task);
     * 
     * incrementNumberOfTasks();
     * }
     * 
     * 
     * return task;
     * }
     */
    /*
     * public TodoTask getTaskAtmoment() {
     * return taskAtmoment;
     * }
     * 
     * public void setTaskAtmoment(TodoTask taskAtmoment) {
     * this.taskAtmoment = taskAtmoment;
     * }
     * 
     * public HashMap<String, TodoTask> getTodoTask() {
     * return todoTask;
     * }
     * 
     * public void setTodoTask(HashMap<String, TodoTask> todoTask) {
     * this.todoTask = todoTask;
     * }
     */
}
