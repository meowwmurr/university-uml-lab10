class ResearchAssociate extends Employee {
    final String fieldOfStudy;

    ResearchAssociate(String ssNo, String name, String email, String fieldOfStudy) {
        super(ssNo, name, email);
        this.fieldOfStudy = fieldOfStudy;
    }
}
