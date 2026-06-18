package project.bd.bot;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import project.bd.logic.League;
import project.bd.logic.Season;
import project.bd.logic.Team;

/** Sesión conversacional independiente de un usuario de Telegram. */
public class UserBot {

    private final long userId;
    private String userName;
    private UserState state;

    private League leagueSelected;
    private Season seasonSelected;
    private Team team1Selected;
    private Team team2Selected;
    private LocalDate dateSelected;

    private ManagedEntity managedEntity;
    private CrudAction crudAction;
    private Object selectedRecord;
    private FormField pendingField;
    private final Map<String, Object> formValues;
    private final List<Object> selectionOptions;
    private final List<String> selectionLabels;
    private int selectionPage;

    public UserBot(long userId, String userName) {
        this.userId = userId;
        this.userName = userName;
        this.state = UserState.MAIN_MENU;
        this.formValues = new LinkedHashMap<>();
        this.selectionOptions = new ArrayList<>();
        this.selectionLabels = new ArrayList<>();
    }

    public long getUserId() {
        return userId;
    }

    public String getUserName() {
        return userName;
    }

    public void setUserName(String userName) {
        this.userName = userName;
    }

    public UserState getState() {
        return state;
    }

    public void setState(UserState state) {
        this.state = state;
    }

    public League getLeagueSelected() {
        return leagueSelected;
    }

    public void setLeagueSelected(League leagueSelected) {
        this.leagueSelected = leagueSelected;
    }

    public Season getSeasonSelected() {
        return seasonSelected;
    }

    public void setSeasonSelected(Season seasonSelected) {
        this.seasonSelected = seasonSelected;
    }

    public Team getTeam1Selected() {
        return team1Selected;
    }

    public void setTeam1Selected(Team team1Selected) {
        this.team1Selected = team1Selected;
    }

    public Team getTeam2Selected() {
        return team2Selected;
    }

    public void setTeam2Selected(Team team2Selected) {
        this.team2Selected = team2Selected;
    }

    public LocalDate getDateSelected() {
        return dateSelected;
    }

    public void setDateSelected(LocalDate dateSelected) {
        this.dateSelected = dateSelected;
    }

    public ManagedEntity getManagedEntity() {
        return managedEntity;
    }

    public void setManagedEntity(ManagedEntity managedEntity) {
        this.managedEntity = managedEntity;
    }

    public CrudAction getCrudAction() {
        return crudAction;
    }

    public void setCrudAction(CrudAction crudAction) {
        this.crudAction = crudAction;
    }

    public Object getSelectedRecord() {
        return selectedRecord;
    }

    public void setSelectedRecord(Object selectedRecord) {
        this.selectedRecord = selectedRecord;
    }

    public FormField getPendingField() {
        return pendingField;
    }

    public void setPendingField(FormField pendingField) {
        this.pendingField = pendingField;
    }

    public Map<String, Object> getFormValues() {
        return formValues;
    }

    public List<Object> getSelectionOptions() {
        return selectionOptions;
    }

    public List<String> getSelectionLabels() {
        return selectionLabels;
    }

    public int getSelectionPage() {
        return selectionPage;
    }

    public void setSelectionPage(int selectionPage) {
        this.selectionPage = selectionPage;
    }

    public void setSelectionData(List<Object> options, List<String> labels) {
        selectionOptions.clear();
        selectionOptions.addAll(options);
        selectionLabels.clear();
        selectionLabels.addAll(labels);
        selectionPage = 0;
    }

    public void clearReportContext() {
        team1Selected = null;
        team2Selected = null;
        dateSelected = null;
    }

    public void clearSeasonContext() {
        seasonSelected = null;
        clearReportContext();
    }

    public void resetReportNavigation() {
        leagueSelected = null;
        clearSeasonContext();
    }

    public void resetManagementContext() {
        managedEntity = null;
        crudAction = null;
        selectedRecord = null;
        pendingField = null;
        formValues.clear();
        selectionOptions.clear();
        selectionLabels.clear();
        selectionPage = 0;
    }

    public void beginForm() {
        selectedRecord = null;
        pendingField = null;
        formValues.clear();
        selectionOptions.clear();
        selectionLabels.clear();
        selectionPage = 0;
    }

    public void resetAll() {
        resetReportNavigation();
        resetManagementContext();
        state = UserState.MAIN_MENU;
    }
}
